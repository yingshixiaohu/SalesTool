export function formatMoney(value?: number) {
  if (!value) return "--";
  return `$${Number(value).toLocaleString("en-US", { maximumFractionDigits: 2 })}`;
}

export function formatDate(value?: string) {
  if (!value) return "--";
  return new Date(value).toLocaleString();
}
