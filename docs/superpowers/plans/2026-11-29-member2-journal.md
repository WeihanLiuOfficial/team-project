# Member 2 Journal Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans.

**Goal:** Finish Member 2 photo search, annotations, local persistence and Swing screen.
**Architecture:** Three use cases, ports, adapters, immutable entity values, composition root.
**Tech Stack:** Java 11, Maven, Gson 2.15.0, JUnit 5.11.4, Swing.
**Spec:** ../specs/2026-11-29-member2-journal-design.md

## Global Constraints
Keep entity commit intact. Work on codex/member2-entities. Follow existing package style.
No edits to satellite functionality. Runtime credentials not needed by this NASA endpoint.

## Review Focus
Pagination and camera A/B mapping; corrupt-file preservation; failed-save feedback;
null/nonfinite inputs; EDT handoff and closing while loading images.

## Task 1: Domain and data
- [x] Add real fixture tests for HTTP query/response mapping and journal round trips.
- [x] Observe missing-class failures, implement JournalEntry, PhotoPage, ports and DAOs.
- [x] Confirm normal, empty, failure, cache, malformed and multi-entry save tests pass.

## Task 2: Use cases and adapters
- [x] Test search validation, save validation, errors and presentation states with fakes.
- [x] Implement three use cases, controller, presenter and immutable view model states.
- [x] Run complete suite.

## Task 3: Swing and handoff
- [x] Add headless Swing rendering/interaction checks, then implement panel and launcher.
- [x] Verify live NASA metadata/image retrieval, persistence reload and Java 11 compilation.
- [x] Document run instructions and architecture, run full tests and independent review.
- [x] Commit implementation locally; prepare PR-ready handoff.

## Execution notes
- Data tests initially failed for absent adapters, then passed after implementation.
- Use-case, adapter and view tests each had a missing-class red run before implementation.
- Review fixes: failed query pagination and failed-image reselection reproduced with two
  failing UI assertions; fixed at their state transitions; full suite now 53/53 passing.
- Ruling: retain the already-approved branch in the dedicated clone; no extra worktree.
- Ruling: create a complete Member 2 standalone launcher, leaving shared navigation to
  team integration. JSON file defaults and pagination are documented in the design.
