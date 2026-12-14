package com.costaazul.api.vessel.service;

import com.costaazul.api.exception.BusinessConflictException;
import com.costaazul.api.exception.ResourceNotFoundException;
import com.costaazul.api.vessel.domain.Company;
import com.costaazul.api.vessel.domain.Vessel;
import com.costaazul.api.vessel.domain.VesselDocument;
import com.costaazul.api.vessel.dto.PagedVesselResponseDTO;
import com.costaazul.api.vessel.dto.VesselRequestDTO;
import com.costaazul.api.vessel.dto.VesselResponseDTO;
import com.costaazul.api.vessel.dto.VesselSummaryDTO;
import com.costaazul.api.vessel.repository.CompanyRepository;
import com.costaazul.api.vessel.repository.VesselDocumentRepository;
import com.costaazul.api.vessel.repository.VesselRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class VesselService {

    private final VesselRepository vesselRepository;
    private final CompanyRepository companyRepository;
    private final VesselDocumentRepository documentRepository;
    private final JdbcTemplate jdbcTemplate;

    public VesselService(
            VesselRepository vesselRepository,
            CompanyRepository companyRepository,
            VesselDocumentRepository documentRepository,
            JdbcTemplate jdbcTemplate
    ) {
        this.vesselRepository = vesselRepository;
        this.companyRepository = companyRepository;
        this.documentRepository = documentRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public VesselResponseDTO createVessel(VesselRequestDTO dto) {
        if (vesselRepository.existsByImoNumber(dto.imoNumber())) {
            throw new BusinessConflictException(
                    "Já existe uma embarcação cadastrada com este número IMO."
            );
        }

        if (vesselRepository.existsByNationalRegistrationNumber(dto.nationalRegistrationNumber())) {
            throw new BusinessConflictException(
                    "Já existe uma embarcação com este Número de Registro Nacional."
            );
        }

        if (dto.idManager() != null && !vesselRepository.existsEmployeeById(dto.idManager())) {
            throw new ResourceNotFoundException(
                    "Gerente responsável (idManager) não encontrado na base de funcionários."
            );
        }

        Company company = (dto.idCompany() != null)
                ? companyRepository.findById(dto.idCompany())
                .orElseThrow(() -> new ResourceNotFoundException("Empresa responsável não encontrada."))
                : companyRepository.findByCompanyName("Costa Azul Cruzeiros")
                .orElseGet(() -> {
                    Company defaultCompany = new Company();
                    defaultCompany.setCompanyName("Costa Azul Cruzeiros");
                    defaultCompany.setTaxId("00.000.000/0001-00");
                    return companyRepository.save(defaultCompany);
                });

        Vessel vessel = new Vessel();
        vessel.setCompany(company);
        vessel.setVesselName(dto.vesselName());
        vessel.setNationalRegistrationNumber(dto.nationalRegistrationNumber());
        vessel.setFlag(dto.flag());
        vessel.setImoNumber(dto.imoNumber());
        vessel.setPhotoUrl(dto.photoUrl());
        vessel.setYearBuilt(dto.yearBuilt());
        vessel.setShipyard(dto.shipyard());
        vessel.setGrossTonnage(dto.grossTonnage());
        vessel.setDeadweightTonnage(dto.deadweightTonnage());
        vessel.setLengthOverall(dto.lengthOverall());
        vessel.setMaxBeam(dto.maxBeam());
        vessel.setOperatingDraft(dto.operatingDraft());
        vessel.setMaxServiceSpeed(dto.maxServiceSpeed());
        vessel.setMainPropulsion(dto.mainPropulsion());
        vessel.setMaxPassengerCapacity(dto.maxPassengerCapacity());
        vessel.setMaxCrewCapacity(dto.maxCrewCapacity());
        vessel.setLifeboatTotalCapacity(dto.lifeboatTotalCapacity());
        vessel.setClassificationSociety(dto.classificationSociety());
        vessel.setIsmCertification(dto.ismCertification());
        vessel.setCertificateExpiryDate(dto.certificateExpiryDate());
        vessel.setOperationalStatus(
                dto.operationalStatus() != null ? dto.operationalStatus().toUpperCase() : "ACTIVE"
        );
        vessel.setIdHomePort(dto.idHomePort());
        vessel.setMainTerminal(dto.mainTerminal());
        vessel.setIdManager(dto.idManager());
        vessel.setOperationalEmail(dto.operationalEmail());

        Vessel savedVessel = vesselRepository.save(vessel);

        if (dto.documents() != null && !dto.documents().isEmpty()) {
            for (VesselRequestDTO.DocumentDTO docDto : dto.documents()) {
                VesselDocument doc = new VesselDocument();
                doc.setVessel(savedVessel);
                doc.setDocumentType(docDto.documentType());
                doc.setFileName(docDto.fileName());
                doc.setFileUrl(docDto.fileUrl());
                doc.setMimeType(docDto.mimeType());
                doc.setFileSizeBytes(docDto.fileSizeBytes());
                documentRepository.save(doc);
            }
        }

        return getVesselById(savedVessel.getIdVessel());
    }

    // LISTAGEM PAGINADA COM FILTROS (Mantida com a estrutura da equipe)
    @Transactional(readOnly = true)
    public PagedVesselResponseDTO listVessels(
            String nome,
            String status,
            String porto,
            UUID idPorto,
            String conformidade,
            int page,
            int limit
    ) {
        int pageIndex = Math.max(0, page - 1);
        int pageSize = Math.max(1, limit);

        Pageable pageable = PageRequest.of(
                pageIndex,
                pageSize,
                Sort.by("vesselName").ascending()
        );

        String searchFilter = (nome == null) ? "" : nome.trim();
        String statusFilter = normalizeStatusFilter(status);
        String portoFilter = (porto == null) ? "" : porto.trim();
        String conformidadeFilter = normalizeConformidadeFilter(conformidade);

        LocalDate today = LocalDate.now();
        LocalDate warningLimitDate = today.plusDays(30);

        Page<Vessel> vesselPage = vesselRepository.searchVessels(
                searchFilter,
                portoFilter,
                idPorto,
                statusFilter,
                conformidadeFilter,
                today,
                warningLimitDate,
                pageable
        );

        List<VesselSummaryDTO> summaries = vesselPage.getContent()
                .stream()
                .map(this::mapToSummaryDTO)
                .toList();

        return new PagedVesselResponseDTO(
                summaries,
                page,
                pageSize,
                vesselPage.getTotalElements(),
                vesselPage.getTotalPages()
        );
    }

    // NORMALIZA O FILTRO DE STATUS OPERACIONAL
    private String normalizeStatusFilter(String rawFilter) {
        if (rawFilter == null || rawFilter.isBlank()
                || rawFilter.equalsIgnoreCase("TODOS")
                || rawFilter.equalsIgnoreCase("TODAS")
                || rawFilter.equalsIgnoreCase("ALL")) {
            return "";
        }

        return switch (rawFilter.trim().toUpperCase()) {
            case "EM_OPERACAO", "EM OPERAÇÃO", "EM OPERACAO", "ACTIVE" -> "ACTIVE";
            case "INDISPONIVEL", "INDISPONÍVEL", "UNAVAILABLE" -> "UNAVAILABLE";
            case "INATIVO", "DESATIVADO", "FORA_DE_SERVICO", "FORA DE SERVIÇO", "FORA DE SERVICO", "INACTIVE" -> "INACTIVE";
            default -> rawFilter.trim().toUpperCase();
        };
    }

    // NORMALIZA O FILTRO DE CONFORMIDADE
    private String normalizeConformidadeFilter(String rawFilter) {
        if (rawFilter == null || rawFilter.isBlank()
                || rawFilter.equalsIgnoreCase("TODOS")
                || rawFilter.equalsIgnoreCase("TODAS")
                || rawFilter.equalsIgnoreCase("ALL")) {
            return "";
        }

        return rawFilter.trim().toUpperCase();
    }

    @Transactional(readOnly = true)
    public VesselResponseDTO getVesselById(UUID idVessel) {
        Vessel v = vesselRepository.findWithCompanyByIdVessel(idVessel)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Embarcação não encontrada com o ID: " + idVessel
                ));

        long deckCount = vesselRepository.countDecksByVesselId(idVessel);
        long cabinCount = vesselRepository.countCabinsByVesselId(idVessel);
        long totalAreas = vesselRepository.countAreasByVesselId(idVessel);

        List<VesselResponseDTO.DocumentResponseDTO> docs =
                documentRepository.findByVesselIdVessel(idVessel)
                        .stream()
                        .map(d -> new VesselResponseDTO.DocumentResponseDTO(
                                d.getIdDocument(),
                                d.getDocumentType(),
                                d.getFileName(),
                                d.getFileUrl(),
                                d.getMimeType(),
                                d.getFileSizeBytes(),
                                d.getUploadedAt()
                        ))
                        .toList();

        return new VesselResponseDTO(
                v.getIdVessel(),
                v.getCompany().getIdCompany(),
                v.getCompany().getCompanyName(),
                v.getVesselName(),
                v.getNationalRegistrationNumber(),
                v.getFlag(),
                v.getImoNumber(),
                v.getPhotoUrl(),
                v.getYearBuilt(),
                v.getShipyard(),
                v.getGrossTonnage(),
                v.getDeadweightTonnage(),
                v.getLengthOverall(),
                v.getMaxBeam(),
                v.getOperatingDraft(),
                v.getMaxServiceSpeed(),
                v.getMainPropulsion(),
                v.getMaxPassengerCapacity(),
                v.getMaxCrewCapacity(),
                v.getLifeboatTotalCapacity(),
                v.getClassificationSociety(),
                v.getIsmCertification(),
                v.getCertificateExpiryDate(),
                v.getOperationalStatus(),
                v.getIdHomePort(),
                v.getMainTerminal(),
                v.getIdManager(),
                v.getOperationalEmail(),
                deckCount,
                cabinCount,
                totalAreas,
                docs,
                v.getCreatedAt(),
                v.getUpdatedAt()
        );
    }

    // EDITAR EMBARCAÇÃO
    @Transactional
    public VesselResponseDTO updateVessel(UUID idVessel, VesselRequestDTO dto) {
        Vessel vessel = vesselRepository.findWithCompanyByIdVessel(idVessel)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Embarcação não encontrada com o ID: " + idVessel
                ));

        // Valida o novo IMO
        if (dto.imoNumber() != null && !dto.imoNumber().isBlank()) {
            if (vesselRepository.existsByImoNumberAndIdVesselNot(dto.imoNumber(), idVessel)) {
                throw new BusinessConflictException(
                        "Já existe outra embarcação cadastrada com este número IMO."
                );
            }
            vessel.setImoNumber(dto.imoNumber());
        }

        // Valida o novo Registro Nacional
        if (dto.nationalRegistrationNumber() != null
                && !dto.nationalRegistrationNumber().isBlank()) {
            if (vesselRepository.existsByNationalRegistrationNumberAndIdVesselNot(
                    dto.nationalRegistrationNumber(), idVessel
            )) {
                throw new BusinessConflictException(
                        "Já existe outra embarcação com este Número de Registro Nacional."
                );
            }
            vessel.setNationalRegistrationNumber(dto.nationalRegistrationNumber());
        }

        // Valida se o idManager existe na tabela users.employee
        if (dto.idManager() != null) {
            if (!vesselRepository.existsEmployeeById(dto.idManager())) {
                throw new ResourceNotFoundException(
                        "Gerente responsável (idManager) não encontrado na base de funcionários."
                );
            }
            vessel.setIdManager(dto.idManager());
        }

        if (dto.idCompany() != null) {
            Company company = companyRepository.findById(dto.idCompany())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Empresa responsável não encontrada."
                    ));
            vessel.setCompany(company);
        }

        // Informações Básicas
        if (dto.vesselName() != null && !dto.vesselName().isBlank()) vessel.setVesselName(dto.vesselName());
        if (dto.flag() != null && !dto.flag().isBlank()) vessel.setFlag(dto.flag());
        if (dto.photoUrl() != null) vessel.setPhotoUrl(dto.photoUrl());
        if (dto.yearBuilt() != null) vessel.setYearBuilt(dto.yearBuilt());

        // Especificações Técnicas e Dimensões
        if (dto.shipyard() != null && !dto.shipyard().isBlank()) vessel.setShipyard(dto.shipyard());
        if (dto.grossTonnage() != null) vessel.setGrossTonnage(dto.grossTonnage());
        if (dto.deadweightTonnage() != null) vessel.setDeadweightTonnage(dto.deadweightTonnage());
        if (dto.lengthOverall() != null) vessel.setLengthOverall(dto.lengthOverall());
        if (dto.maxBeam() != null) vessel.setMaxBeam(dto.maxBeam());
        if (dto.operatingDraft() != null) vessel.setOperatingDraft(dto.operatingDraft());
        if (dto.maxServiceSpeed() != null) vessel.setMaxServiceSpeed(dto.maxServiceSpeed());
        if (dto.mainPropulsion() != null) vessel.setMainPropulsion(dto.mainPropulsion());

        // Capacidade e Acomodação
        if (dto.maxPassengerCapacity() != null) vessel.setMaxPassengerCapacity(dto.maxPassengerCapacity());
        if (dto.maxCrewCapacity() != null) vessel.setMaxCrewCapacity(dto.maxCrewCapacity());
        if (dto.lifeboatTotalCapacity() != null) vessel.setLifeboatTotalCapacity(dto.lifeboatTotalCapacity());

        // Certificações e Conformidade
        if (dto.classificationSociety() != null) vessel.setClassificationSociety(dto.classificationSociety());
        if (dto.ismCertification() != null) vessel.setIsmCertification(dto.ismCertification());
        if (dto.certificateExpiryDate() != null) vessel.setCertificateExpiryDate(dto.certificateExpiryDate());
        if (dto.operationalStatus() != null && !dto.operationalStatus().isBlank()) {
            vessel.setOperationalStatus(dto.operationalStatus().toUpperCase());
        }

        // Base Operacional e Gestão
        if (dto.idHomePort() != null) vessel.setIdHomePort(dto.idHomePort());
        if (dto.mainTerminal() != null) vessel.setMainTerminal(dto.mainTerminal());
        if (dto.operationalEmail() != null) vessel.setOperationalEmail(dto.operationalEmail());

        Vessel updatedVessel = vesselRepository.save(vessel);

        // Novos documentos enviados durante a edição
        if (dto.documents() != null && !dto.documents().isEmpty()) {
            for (VesselRequestDTO.DocumentDTO docDto : dto.documents()) {
                VesselDocument doc = new VesselDocument();
                doc.setVessel(updatedVessel);
                doc.setDocumentType(docDto.documentType());
                doc.setFileName(docDto.fileName());
                doc.setFileUrl(docDto.fileUrl());
                doc.setMimeType(docDto.mimeType());
                doc.setFileSizeBytes(docDto.fileSizeBytes());
                documentRepository.save(doc);
            }
        }

        return getVesselById(updatedVessel.getIdVessel());
    }

    private VesselSummaryDTO mapToSummaryDTO(Vessel v) {
        long deckCount = vesselRepository.countDecksByVesselId(v.getIdVessel());
        String complianceStatus = evaluateCompliance(v.getCertificateExpiryDate());

        return new VesselSummaryDTO(
                v.getIdVessel(),
                v.getVesselName(),
                v.getCompany().getCompanyName(),
                v.getImoNumber(),
                v.getPhotoUrl(),
                v.getOperationalStatus(),
                v.getMaxPassengerCapacity(),
                deckCount,
                v.getMaxCrewCapacity(),
                v.getIdHomePort(),
                v.getMainTerminal(),
                v.getCertificateExpiryDate(),
                complianceStatus
        );
    }

    private String evaluateCompliance(LocalDate expiryDate) {
        if (expiryDate == null) {
            return "Sem certificado registado";
        }

        long daysUntilExpiry = ChronoUnit.DAYS.between(LocalDate.now(), expiryDate);

        if (daysUntilExpiry < 0) {
            return "Certificado vencido";
        } else if (daysUntilExpiry <= 30) {
            return "1 certificado vence em " + daysUntilExpiry + " dias";
        }

        return "Conformidade em dia";
    }

    // DESATIVAR EMBARCAÇÃO (Preserva histórico de viagens)
    @Transactional
    public VesselResponseDTO deactivateVessel(UUID idVessel, String confirmacao) {
        Vessel vessel = vesselRepository.findWithCompanyByIdVessel(idVessel)
                .orElseThrow(() -> new ResourceNotFoundException("Embarcação não encontrada com o ID: " + idVessel));

        validateConfirmation(vessel, confirmacao);

        vessel.setOperationalStatus("INACTIVE");
        vessel.setUnavailabilityReason(null);
        vesselRepository.save(vessel);

        return getVesselById(idVessel);
    }

    // EXCLUIR PERMANENTEMENTE (Permitido se o navio não possuir nenhuma viagem registrada)
    @Transactional
    public void deleteVessel(UUID idVessel, String confirmacao) {
        Vessel vessel = vesselRepository.findById(idVessel)
                .orElseThrow(() -> new ResourceNotFoundException("Embarcação não encontrada com o ID: " + idVessel));

        if (hasRegisteredVoyages(idVessel)) {
            throw new BusinessConflictException(
                    "Não é possível excluir esta embarcação pois existem viagens registradas vinculadas a ela. Utilize a opção de desativação."
            );
        }

        validateConfirmation(vessel, confirmacao);
        vesselRepository.delete(vessel);
    }

    private void validateConfirmation(Vessel vessel, String confirmacao) {
        if (confirmacao != null && !confirmacao.isBlank()) {
            String input = confirmacao.trim();
            boolean matchesName = vessel.getVesselName() != null
                    && vessel.getVesselName().equalsIgnoreCase(input);
            boolean matchesImo = vessel.getImoNumber() != null
                    && (vessel.getImoNumber().equalsIgnoreCase(input)
                    || ("IMO " + vessel.getImoNumber()).equalsIgnoreCase(input));
            boolean matchesReg = vessel.getNationalRegistrationNumber() != null
                    && vessel.getNationalRegistrationNumber().equalsIgnoreCase(input);

            if (!matchesName && !matchesImo && !matchesReg) {
                throw new IllegalArgumentException(
                        "Confirmação inválida: o nome ou código informado não corresponde à embarcação selecionada."
                );
            }
        }
    }

    private void applyOperationalStatusAndReason(Vessel vessel, String newStatus, String newReason) {
        if (newStatus != null && !newStatus.isBlank()) {
            vessel.setOperationalStatus(newStatus.trim().toUpperCase());
        }

        if (newReason != null) {
            vessel.setUnavailabilityReason(newReason.trim());
        }

        if ("UNAVAILABLE".equals(vessel.getOperationalStatus())) {
            if (vessel.getUnavailabilityReason() == null || vessel.getUnavailabilityReason().isBlank()) {
                throw new IllegalArgumentException(
                        "É obrigatório informar o motivo da indisponibilidade quando o status for UNAVAILABLE."
                );
            }
        } else {
            // Se voltou a operar (ACTIVE) ou foi desativado (INACTIVE), limpa o motivo antigo
            vessel.setUnavailabilityReason(null);
        }
    }

    private boolean hasRegisteredVoyages(UUID idVessel) {
        String tableExists = jdbcTemplate.queryForObject(
                "SELECT to_regclass('voyage.voyage')", String.class
        );
        if (tableExists == null) {
            return false; // Tabela de viagens ainda não existe no banco
        }
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM voyage.voyage WHERE id_vessel = ?)",
                Boolean.class,
                idVessel
        );
        return Boolean.TRUE.equals(exists);
    }
}