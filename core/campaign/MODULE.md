# core/campaign

## Responsibility

The campaign model, its use cases and the text rules shared by campaigns, NPCs and locations
(spec 004, ADR-0010). Pure Kotlin: no persistence, no REST.

## API

Package `io.github.ertyio.suiterol.core.campaign.domain`:

- `Campaign(id, name, description?, createdAt, lastUsedAt)` and `CampaignId` (UUIDv7, `generate()`).
- `NameKey.of(text)`: the "same name" key (trim, collapse spaces, lowercase, fold diacritics with a pure
  Kotlin table for Latin-1 Supplement and Latin Extended-A; letters without a decomposition such as
  ß, æ, ø, ł are only lowercased).
- `TextRules` (limits: name 120, disambiguator 60, tag 40, campaign description 500, long text 10,000;
  `validate { required / optional / tags }`), `FieldError(field, code)`, `FieldErrorCode`
  (`required`, `too-long`), `InvalidFields(errors)` exception.

Package `io.github.ertyio.suiterol.core.campaign.application`:

- Ports: `CampaignCatalog` (index rows), `CampaignStorage` (`create`, `open` -> `StorageOpenResult`
  `Opened` / `NewerVersion`, `delete`), `CampaignContents` (`counts` per `EntityType`). Time comes from
  `kotlin.time.Clock`.
- Use cases (`operator fun invoke`): `CreateCampaign`, `ListCampaigns` (last use, newest first),
  `GetCampaign` (-> `CampaignDetails`), `OpenCampaign` (records last use), `UpdateCampaign`
  (`Change.Keep` / `Change.Set`), `DeleteCampaign` (exact `confirmName`).
- Errors (`CampaignError`): `CampaignNotFound`, `CampaignNameTaken`, `CampaignNewerVersion`,
  `DeletionNotConfirmed`.

## Out of scope

Implementations of the ports, `index.db`, REST and problem mapping, the entities of any feature, the
duplicate-name rule of NPCs and locations (it lives in their features and uses `NameKey`).

## Allowed dependencies

`core/entity-graph`; Kotlin stdlib and kotlinx only.
