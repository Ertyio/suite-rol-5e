// SPDX-License-Identifier: AGPL-3.0-or-later
import { apiClient } from "../api/client";
import type { MentionItem } from "./MentionList";
import type { MentionContext } from "./mentionExtension";

/** At most this many entities are suggested (FR-001). */
const SUGGESTION_LIMIT = 8;

/**
 * The entities whose name (or disambiguator) starts like `query`, without the sheet being edited. Only the name
 * group is searched, never the content of the texts (FR-001).
 */
export async function searchMentions(
  campaignId: string,
  query: string,
  exclude: string | undefined,
  signal: AbortSignal,
): Promise<MentionItem[]> {
  const { data } = await apiClient.GET("/api/campaigns/{campaignId}/search", {
    params: {
      path: { campaignId },
      query: {
        q: query,
        match: "names",
        limit: String(SUGGESTION_LIMIT),
        ...(exclude ? { exclude } : {}),
      },
    },
    signal,
  });
  return (data?.results ?? []).map((result) => ({
    id: result.id,
    type: result.type,
    name: result.name,
    alias: result.alias,
    disambiguator: result.disambiguator,
    draft: result.draft,
    rumor: result.rumor,
  }));
}

/** What the mentions of one editor depend on; it changes while the editor, created once, lives on. */
export interface MentionSourceState {
  campaignId: string | undefined;
  /** The sheet being edited, never suggested. */
  entityId: string | undefined;
  open: (id: string) => void;
}

/**
 * The `MentionContext` of one editor. The editor builds its extensions once, so the context reads the current
 * campaign, sheet and navigation from here instead of capturing the values of its first render.
 */
export class MentionSource {
  private state: MentionSourceState;

  constructor(state: MentionSourceState) {
    this.state = state;
  }

  update(state: MentionSourceState) {
    this.state = state;
  }

  readonly context: MentionContext = {
    search: (query, signal) =>
      this.state.campaignId
        ? searchMentions(this.state.campaignId, query, this.state.entityId, signal)
        : Promise.resolve([]),
    open: (id) => this.state.open(id),
    entityName: (id) => this.nameOf(id),
  };

  private readonly names = new Map<string, Promise<string | null>>();

  /** The current name of an entity of the campaign; asked once per entity while the editor lives. */
  nameOf(id: string): Promise<string | null> {
    const campaignId = this.state.campaignId;
    if (!campaignId) return Promise.resolve(null);
    const key = `${campaignId}:${id}`;
    let name = this.names.get(key);
    if (!name) {
      name = fetchEntityName(campaignId, id).catch(() => null);
      this.names.set(key, name);
    }
    return name;
  }
}

/** The current name of an entity, whatever its type, or null when the campaign has no such entity. */
export async function fetchEntityName(campaignId: string, id: string): Promise<string | null> {
  const { data, response } = await apiClient.GET(
    "/api/campaigns/{campaignId}/entities/{entityId}",
    { params: { path: { campaignId, entityId: id } } },
  );
  return response.ok && data ? data.name : null;
}
