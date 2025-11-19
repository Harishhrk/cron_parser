# CronParser

A tiny single-file Java utility that parses cron-like expressions and prints expanded schedules for five time fields plus a command.

## What this repository contains

- `CronParser.java` — the entire program (default package). It reads a single quoted argument: five time fields followed by a command, expands the time fields, and prints five lines of numeric values followed by the `command` line.

## Quick start

Compile:

```bash
javac CronParser.java
```

Run (argument must be quoted so the command part can contain spaces):

```bash
java CronParser "*/15 0 1,15 * 1-5 /usr/bin/find"
```

This prints the expanded values for minute, hour, day of month, month, day of week (in that order), each line prefixed by a 14-character-padded field name, then a `command` line with the raw command string.

## Input contract

- The program expects exactly one command-line argument (a single string) containing 6+ whitespace-separated tokens: the first five are the time fields and the remainder is the command. If `args.length != 1`, the program exits with status `1`.
- Tokenization splits on whitespace. If tokenization yields fewer than 6 tokens, the program prints an error and exits with status `2`.

## Field mapping and ranges

The per-field metadata lives in `FIELD_INFO` (see `CronParser.java`):

- Index 0 — `minute` (0–59)
- Index 1 — `hour` (0–23)
- Index 2 — `day of month` (1–31)
- Index 3 — `month` (1–12)
- Index 4 — `day of week` (0–6)

Note: day-of-week `7` is normalized to `0` (Sunday) by `normalizeDowIfNeeded`.

## Supported cron syntaxes

`CronParser` supports the following token forms in each field:

- `*` — expands to the full range for that field
- Lists with commas (e.g., `1,2,5`)
- Ranges with hyphen (e.g., `1-5`)
- Steps using `/` (e.g., `*/15`, `1-5/2`, `5/10`)

Validation is strict: numeric tokens are parsed with `Integer.parseInt` and bounds are enforced. Parsing errors throw `IllegalArgumentException` and the program exits with status `3`.

## Output format

Each of the first five output lines is formatted as:

```
<field-name-padded-to-14-chars> <space-separated numeric values>
```

The final line is:

```
command        <raw command string>
```

(Spacing is controlled by `padFieldName` — if you change the width, update that method for alignment.)

## Error codes

- `1` — incorrect argument count (usage)
- `2` — tokenization produced fewer than 6 tokens (invalid input)
- `3` — parsing/validation error for a specific field (e.g., out-of-range value, invalid integer)

## Extension notes for contributors

- To add support for named months or weekdays (e.g., `JAN`, `MON`), add a small token normalization layer in `expandField` before integer parsing, and update `FIELD_INFO` if needed.
- If you change output formatting (width or field order), update `padFieldName` and any README examples accordingly.
- This repo has no build system or tests. When adding behavior, include small runnable examples under `examples/` and consider adding a short `run.sh` and a minimal test harness.

## Where to look in the code

Search `CronParser.java` for these symbols:

- `FIELD_INFO`
- `expandField`
- `normalizeDowIfNeeded`
- `padFieldName`
- `splitIntoFivePlusCommand`

These contain the core logic for parsing, validation, and output.