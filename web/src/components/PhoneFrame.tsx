import type { ReactNode } from 'react';

interface PhoneFrameProps {
  src: string;
  alt: string;
  className?: string;
  priority?: boolean;
  onClick?: () => void;
  overlay?: ReactNode;
}

export function PhoneFrame({
  src,
  alt,
  className = '',
  priority = false,
  onClick,
  overlay,
}: PhoneFrameProps) {
  const interactive = Boolean(onClick);
  return (
    <div
      className={`relative rounded-[2.2rem] border border-zinc-800 bg-[#121215] p-2 shadow-[0_24px_60px_-24px_rgba(0,0,0,0.85)] ${
        interactive ? 'cursor-zoom-in transition-transform duration-300 ease-[cubic-bezier(0.16,1,0.3,1)] hover:-translate-y-0.5' : ''
      } ${className}`}
      onClick={onClick}
      role={interactive ? 'button' : undefined}
      tabIndex={interactive ? 0 : undefined}
      onKeyDown={
        interactive
          ? (e) => {
              if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                onClick?.();
              }
            }
          : undefined
      }
      aria-label={interactive ? `Enlarge screenshot: ${alt}` : undefined}
    >
      <div className="relative overflow-hidden rounded-[1.75rem] border border-white/5 bg-[#0A0A0C]">
        <img
          src={src}
          alt={alt}
          loading={priority ? 'eager' : 'lazy'}
          decoding="async"
          className="block h-auto w-full select-none object-cover"
          draggable={false}
        />
        {overlay}
      </div>
    </div>
  );
}
