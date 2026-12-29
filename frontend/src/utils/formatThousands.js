// 50000 -> "50,000"
export function formatThousands(value) {
  if (value === null || value === undefined || value === "") {
    return "";
  }

  return Number(value).toLocaleString("en-US", { maximumFractionDigits: 0 });
}

// "50,000" -> "50000"
export function parseThousands(text) {
  return text.replace(/\D/g, "").replace(/^0+(?=\d)/, "");
}
