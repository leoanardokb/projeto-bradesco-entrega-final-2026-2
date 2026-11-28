export function Notice({
  tone = "brick",
  children,
}: {
  tone?: "brick" | "accent";
  children: React.ReactNode;
}) {
  const toneClasses =
    tone === "brick" ? "border-brick/30 bg-brick-soft text-brick" : "border-accent/30 bg-accent-soft text-accent";

  return (
    <div className={`rounded-sm border px-4 py-3 text-sm ${toneClasses}`} role="alert">
      {children}
    </div>
  );
}
