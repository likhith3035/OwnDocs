import { memo } from 'react';
import { motion } from 'framer-motion';

export const LiveDot = memo(function LiveDot() {
  return (
    <span className="relative inline-flex h-2 w-2 shrink-0 items-center justify-center" aria-hidden="true">
      <motion.span
        className="absolute inset-0 rounded-full bg-emerald-400/50"
        animate={{ scale: [1, 1.9, 1], opacity: [0.65, 0, 0.65] }}
        transition={{ duration: 2.8, repeat: Infinity, ease: 'easeInOut' }}
      />
      <span className="relative h-1.5 w-1.5 rounded-full bg-emerald-400" />
    </span>
  );
});
