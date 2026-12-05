# Member 2 Entities Implementation Plan

> **For agentic workers:** Use superpowers:executing-plans to implement task-by-task.

**Goal:** Deliver the two approved immutable entities with validation tests.
**Architecture:** Pure Java domain values, isolated from adapters and UI.
**Tech Stack:** Java 11, Maven, JUnit 5.11.4, Surefire 3.5.2.
**Spec:** ../specs/2026-11-29-member2-entities-design.md

## Global Constraints
Java 11 compatibility; no API/UI/storage implementation; keep teammate code unchanged.
Work on codex/member2-entities. Current clone is clean and dedicated to this work;
use the approved independent branch in place without another worktree.

## Review Focus
- Null required values must fail predictably.
- Sol zero is valid, negative Sol is not.
- URLs must identify HTTP(S) hosts; HTTP is not silently rewritten.
- Notes retain multiline formatting and empty notes allow bookmarks.
- Tag mutations must never leak through either constructor input or getter output.

## Task 1: Photo entity
Files: pom.xml, src/main/java/entity/MissionObservation.java,
src/test/java/entity/MissionObservationTest.java.
Interface: constructor in spec; getPhotoId(), getSol(), getCamera(), getDateTaken(),
getImageUrl().
- [x] Add matching JUnit/Surefire configuration and tests for contracts above.
- [x] Run mvn test; confirm failure because MissionObservation is missing.
- [x] Implement constructor/getters and documented validation.
- [x] Run mvn test; expect all tests pass.

## Task 2: Annotation entity
Files: src/main/java/entity/ResearchAnnotation.java,
src/test/java/entity/ResearchAnnotationTest.java.
Interface: constructor in spec; getPhotoId(), getNotes(), getTags(): Set<String>.
- [x] Add tests for nulls, blanks, normalization, stable ordering and defensive copies.
- [x] Run mvn test; confirm failure because ResearchAnnotation is missing.
- [x] Implement minimal immutable entity.
- [x] Run full clean test suite and compile with javac --release 11.
- [x] Obtain independent review and fix material findings; record verification.

## Verification record
- Baseline main: Maven test succeeded (no existing tests).
- Photo tests initially failed compilation because MissionObservation did not exist;
  after implementation: 23 tests passed.
- Annotation tests initially failed compilation because ResearchAnnotation did not exist;
  after implementation: full suite 35 tests passed, no failures/errors/skips.
- javac --release 11: all entity sources compiled successfully.
- Javadoc doclint: succeeded without warnings after completing getter descriptions.
- Independent reviewer: no blocking findings; no product-scope deviations.
- Maven is not on this host's PATH; verification used a temporary Maven 3.9.11 distribution.
- No Checkstyle run or coverage percentage is claimed in this phase.
