const REQUIRED_PUBLIC_URLS = ["NEXT_PUBLIC_API_URL", "NEXT_PUBLIC_SITE_URL"];

function validationError(name, reason) {
  return `${name}: ${reason}`;
}

function validatePublicHttpsUrl(name, value) {
  if (typeof value !== "string" || value.trim() === "") {
    return validationError(name, "brak wymaganej wartości");
  }

  let url;
  try {
    url = new URL(value.trim());
  } catch {
    return validationError(name, "wartość musi być pełnym adresem URL");
  }

  if (url.protocol !== "https:") {
    return validationError(name, "produkcyjny adres musi używać HTTPS");
  }
  if (["localhost", "127.0.0.1", "::1"].includes(url.hostname.toLowerCase())) {
    return validationError(name, "produkcyjny adres nie może wskazywać na localhost");
  }
  if (url.username || url.password || url.search || url.hash) {
    return validationError(name, "adres nie może zawierać danych logowania, zapytania ani fragmentu");
  }
  if (url.pathname !== "/") {
    return validationError(name, "adres musi wskazywać na główny adres usługi, bez dodatkowej ścieżki");
  }

  return null;
}

export function validateProductionPublicEnv(environment) {
  const errors = REQUIRED_PUBLIC_URLS
    .map((name) => validatePublicHttpsUrl(name, environment[name]))
    .filter(Boolean);

  if (errors.length > 0) {
    throw new Error([
      "Nieprawidłowa konfiguracja produkcyjnego frontendu:",
      ...errors.map((error) => `- ${error}`),
      "Ustaw wartości przed uruchomieniem npm run build.",
    ].join("\n"));
  }
}
