import type { ReactNode } from "react";

/**
 * Representa um elemento de ícone React (ex.: componente do `lucide-react`).
 */
export type IconSource = ReactNode;

export interface IconProps {
  icon: IconSource;
  className?: string;
}

/**
 * Componente interno de apoio que padroniza a renderização de ícones nos componentes
 * do Design System. Ícones são decorativos (aria-hidden); o significado deve vir do texto
 * visível ou de um aria-label no elemento interativo.
 */
export function Icon({ icon, className }: IconProps) {
  if (icon === null || icon === undefined || icon === false || icon === "") {
    return null;
  }

  return (
    <span className={className} aria-hidden="true">
      {icon}
    </span>
  );
}
