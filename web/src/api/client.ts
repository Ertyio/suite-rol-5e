// SPDX-License-Identifier: AGPL-3.0-or-later
import createFetchClient from "openapi-fetch";
import createClient from "openapi-react-query";
import type { paths } from "./schema";

// `fetch` is looked up on every call so that tests can stub it after this module is loaded.
export const apiClient = createFetchClient<paths>({
  baseUrl: window.location.origin,
  fetch: (request) => globalThis.fetch(request),
});

export const $api = createClient(apiClient);
