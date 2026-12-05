# TODO

This folder tracks JSesh's outstanding work items ("todos").

Each todo lives in its own file, in the sub-folder matching its status:

| Folder                         | Status                                                     |
| ------------------------------ | ---------------------------------------------------------- |
| [00_wip](./00_wip)             | Work in progress (in theory)                               |
| [01_easy](./01_easy)           | Simple, self-contained tasks                               |
| [02_important](./02_important) | Work that matters for the current direction of the project |
| [03_longterm](./03_longterm)   | Larger, long-term or strategic items                       |
| [04_maybe](./04_maybe)         | Possible evolutions, which may or may not be implemented (some may contradict one another) |


Ideally, placing a todo in `00_wip` means that we intend to include it in the next release.

## Conventions

- Each todo is a single markdown file named `todoYYYYMMDD-NNNNN.md`, where
  the date is when the todo was written (or last substantially reworded)
  and `NNNNN` is a sequence number, unique across every todo, ever — this
  folder and [DONE](../DONE) included. A todo keeps its number when moved
  to DONE (see `done.sh`), and the number is never reused afterwards, so
  use `../addTodo.sh [wip|easy|important|longterm|maybe]` to create new todos
  rather than picking `NNNNN` by hand.
- Each file contains **exactly one** todo, described in UK English.
- When a todo is done, move it to DONE.
- When a todo is superseded or dropped, delete its file too; there is no
  need to keep an explicit archive of abandoned or completed items.
