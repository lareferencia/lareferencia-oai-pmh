# OAI-PMH compatibility contract

This contract defines the behavior that the alignment work must preserve. It is
the checklist for regression fixtures and integration tests.

## Repository behavior

- `Identify` returns the configured repository name, base URL, administrator
  email, earliest datestamp, granularity and deleted-record policy.
- `ListMetadataFormats` lists every configured crosswalk and rejects unknown item
  identifiers according to OAI-PMH.
- `ListSets` exposes configured virtual sets plus Solr community and collection
  facets, with deterministic pagination.
- `ListIdentifiers` and `ListRecords` apply public-access filtering by default.
- `GetRecord` looks up the exact current identifier after safely escaping it for
  Solr.

## Direct DC values

For each supported unqualified term, the bibliographic crosswalks treat a
direct `value` field under the term as an untagged value under `none`.
Preserve document order across depths within each term. Existing selection
rules still apply, including the first eligible main title in METS.
DIM emits a structured field without a language or qualifier. The `xoai`
identity crosswalk preserves the original paths.

The provider reads the stored XML from `item.compile`. To refresh Solr
filters, reindex affected sources and check that direct `dc.type` values
reach `metadata.dc.type` for the thesis and LA Referencia contexts.

## OAI-DC deduplication

For each record in `GetRecord` or `ListRecords`, `oai_dc.xsl` keeps the
first occurrence of each output term, published language and exact text.
Case, accents and whitespace in the text are significant. The comparison
ignores tag case and treats underscores as hyphens. The first spelling is
preserved with hyphen separators.

- Only the fourth DC path component supplies `xml:lang`. For example,
  `dc.title.none.es` and `dc.description.abstract.es` publish Spanish literals.
  The syntax check accepts a two- or three-letter primary subtag and optional
  alphanumeric subtags of one to eight characters. It does not consult a
  language registry. Placeholders such as `none` and `*` produce no attribute.
- A third component alone can be a qualifier. Identical titles under
  `dc.title.es` and `dc.title.pt` therefore yield one untagged title.
  Legacy sibling `language` fields do not supply a tag. `dc:language`
  continues to describe the resource.
- `dc.creator` and `dc.contributor.author` values mapped to the same creator
  collapse only when the text and output language agree. A title and a
  subject with the same text remain distinct.
- DIM exports both `dc.title.es` and `dc.title.none.es` with `lang="es"`
  and no qualifier. It retains real qualifiers and its existing interpretation
  of three-level native DSpace paths. Flat historical qualifiers can still be
  ambiguous in DIM.

The provider leaves stored XML and datestamps unchanged. The `xoai` format
exposes the stored paths. Existing records can coexist with newly converted
values. Only a new harvest can recover a language discarded during ingestion.

## Administrative provenance

The `oai_dc`, `rdf`, `etdms` and `didl` crosswalks exclude administrative
`dc.description.provenance` notes from bibliographic descriptions, whether
values appear directly under the qualifier or under a language or `none`.
Regular descriptions and abstracts remain available. OAI-DC still reports
harvest provenance in `about/provenance`.

This is a display rule. The full `xoai` and `dim` formats continue to expose
these notes when present in the published XML.

## Identifier invariant

The public OAI identifier is the current repository handle. No `oai:` prefix or
other normalization is introduced by this migration. Given the handle
`20.500.12345/678`, all verbs continue to return and accept:

```text
20.500.12345/678
```

## Date behavior

- `from` is inclusive from the first millisecond represented by the request.
- `until` is inclusive through the last millisecond represented by the request.
- A day spans 00:00:00.000 through 23:59:59.999 UTC. An explicit midnight
  ends at 00:00:00.999 UTC. Both bounds are inclusive.
- Both bounds must use the same precision. Impossible dates, reversed ranges,
  offsets and fractional seconds in request arguments return `badArgument`.
- A dependency or runtime upgrade does not alter stored datestamps.

## Resumption tokens

- A token preserves metadata prefix, `from`, `until`, set and offset. The
  existing five-part format accepts UTC seconds and milliseconds internally.
  A malformed date or an unavailable continuation returns `badResumptionToken`.
- Negative, non-numeric, malformed and out-of-range offsets are rejected.
- On an unchanged index, following every token returns each matching record
  once. Offset pagination does not freeze the index across requests.
- A token is not silently accepted with extra request arguments.

## Records and errors

- Private records are never returned by the default context.
- `Identify` advertises transient deletions. `ListIdentifiers`, `ListRecords`
  and `GetRecord` expose deleted headers with the original identifier, sets
  and deletion datestamp, without requiring or returning metadata.
- Missing optional Solr fields do not crash an otherwise valid harvest.
- Unknown identifiers and invalid arguments produce the corresponding OAI error.
- Solr connectivity or query failures are reported as service failures and are
  never represented as an empty successful harvest.

## Required test layers

1. Unit tests for filters, identifier lookup and token formatting.
2. Repository tests against a Solr Testcontainer using the provider's own Solr 9.8-aligned OAI core copy (`lareferencia-oai-pmh/solr.core/oai`); the canonical core in `lareferencia-solr-cores/oai` is still legacy (`LUCENE_42`) and not Solr 9-aligned (see ADR 0001).
3. HTTP tests for every OAI verb and error response.
4. Offline XML Schema validation for representative successful and error OAI
   envelopes. Community metadata payloads are validated separately against each
   configured format schema.
5. Differential tests comparing normalized responses from the old and migrated
   providers against the same read-only Solr dataset.

   > Status (2026-09-23): layer 5 is **pending** — differential tests are not implemented yet.
