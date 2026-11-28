type Tone = "neutral" | "success" | "maroon" | "amber";

const toneClasses: Record<Tone, string> = {
  neutral: "bg-ink/[0.06] text-ink-muted",
  success: "bg-success-soft text-success",
  maroon: "bg-maroon-soft text-maroon",
  amber: "bg-amber-soft text-amber",
};

export function StatusPill({ label, tone }: { label: string; tone: Tone }) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-[0.8rem] font-medium ${toneClasses[tone]}`}
    >
      {label}
    </span>
  );
}
