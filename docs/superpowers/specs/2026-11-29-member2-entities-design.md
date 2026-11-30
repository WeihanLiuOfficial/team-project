# Member 2 entities: approved design

The user approved phase A: immutable Java 11 domain entities and tests for
Curiosity photos and research annotations. No API, persistence or UI in this phase.

## Approaches
A: entities and tests first (selected), matching the teammate's small PR approach.
B: a complete search slice including API and Swing (deferred to keep review focused).

## Contracts
- MissionObservation(String photoId, int sol, String camera, Instant dateTaken,
  String imageUrl): strip surrounding whitespace on ID/camera/URL; reject missing
  text, negative Sol, null date and non-absolute/non-HTTP(S) image addresses.
- ResearchAnnotation(String photoId, String notes, Collection<String> tags):
  nonblank stripped photo ID; nonnull notes (empty allowed and formatting retained);
  nonnull tags with nonnull entries. Strip tags, omit blanks, remove exact duplicates,
  preserve first occurrence order and case. Copy tags and expose an unmodifiable Set.
- Invalid inputs throw IllegalArgumentException. Both classes are final with final
  fields and getters, no framework dependencies. Editing creates a replacement value.
- No artificial scientific calculations, enum restrictions on camera IDs, or network
  work inside entities. URL validation does not assert availability or rewrite schemes.

## Builder decisions
String IDs accommodate NASA numeric IDs and image identifiers; Instant represents UTC.
Tags are case-sensitive; no user-defined length limits. Constructors validate locally.
JUnit 5.11.4 and Surefire 3.5.2 match the teammate's feature branch.
