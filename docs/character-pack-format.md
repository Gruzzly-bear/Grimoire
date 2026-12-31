# Grimoire character pack format

Character packs are UTF-8 JSON files. Pack imports are user-triggered and scoped to the book whose Codex is open. The app accepts files up to 2 MB with at most 500 character entries. A fictional LitRPG-shaped example is in `docs/examples/sample-litrpg-pack.json`.

```json
{
  "format": "grimoire-character-pack",
  "schemaVersion": 1,
  "packId": "example-book-en",
  "bookTitle": "Example Book",
  "authors": "Example Author",
  "characters": [
    {
      "id": "character-stable-id",
      "name": "Mara Vale",
      "aliases": "Mara, The Cartographer",
      "role": "Explorer",
      "description": "An original, concise description written for this pack.",
      "details": "Abilities, affiliations, or other notes.",
      "spoilerWarning": "Optional text hidden until the reader reveals it."
    }
  ]
}
```

`packId` should remain stable when publishing an update. Each character `id` should also remain stable within that pack. Re-importing an unchanged pack updates its pack-owned entries. Entries the reader has edited are preserved. A different pack that repeats an existing character name is skipped as a duplicate.

Packs should contain original short descriptions and source/credit information in their accompanying release notes. Do not include book text, copied publisher descriptions, or cover art. The spoiler warning is an explicit reader-controlled reveal. It does not yet use the reader's chapter position to automatically hide later-volume information.

Packs can be selected from local storage, downloaded from a direct HTTPS URL, or chosen from the optional built-in LitRPG starter list. A combined LitRPG library file can hold multiple series packs. Its `books` array contains ordinary pack sections, and the importer matches each section to a shelf series or skips it. Matching uses known series aliases and numbered-title patterns, then shows one series row with its volume count. Applying a match fills blank series metadata on the matched volumes and stores the cast against the normalized series key so all books in that series can see it. Readers may also import one series directly to the current book.

The bundled combined LitRPG pack currently contains 16 series and 187 named character entries. A second optional library contains Dragonlance and Forgotten Realms universe casts with 49 entries. A pack section can include a `universe` value. When assigned, its characters are shared by every book whose universe matches. Existing series-scoped packs remain available to books in that series. Some profiles mention developments from later books and require the reader to reveal them manually. Matching names and aliases remain visually unchanged in EPUB text and open a character sheet when tapped. Name indexing uses Readium search results and is limited to 150 characters and 2,500 name occurrences per book. Universe pack sources and scope notes are recorded in `docs/fantasy-character-pack-sources.md`. There is no network catalog or hosting service.
