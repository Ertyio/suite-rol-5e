// SPDX-License-Identifier: AGPL-3.0-or-later
import i18next from "i18next";
import { initReactI18next } from "react-i18next";
import es from "../i18n/es.json";

export const i18n = i18next.createInstance();

void i18n.use(initReactI18next).init({
  lng: "es",
  fallbackLng: "es",
  resources: { es: { translation: es } },
  interpolation: { escapeValue: false },
});
