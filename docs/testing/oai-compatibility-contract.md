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
