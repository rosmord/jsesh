# The "TODO" branch

This branch contains **only** the todo files and the tools to manage them. The code lives in the other branches, in particular `master`. Very often, a new feature will be developed in a dedicated branch.

So there is nothing to compile or test here, and this branch is not merged with the code branches.

## Layout

- `TODO/`: outstanding tasks, sorted by status (see `TODO/README.md`, which is the reference):
  - `00_wip`: work in progress (in theory); ideally, planned for the next release;
  - `01_easy`: simple, self-contained tasks;
  - `02_important`: what matters for the current direction of the project;
  - `03_longterm`: larger or strategic items;
  - `04_maybe`: possible evolutions, which may contradict one another.
- `DONE/`: completed tasks.
- `ADR/`: *Architectural Decision Records* (see `ADR/README.md`, and use `ADR/skeleton.md` as a template).
- `layout.md`: notes (in French) on rationalising the layout properties.

## Todos

- One file per todo, and **only one** todo per file.
- Todos are written in **UK** English.
- File name: `todoYYYYMMDD-NNNNN.md`. The date is when the todo was written (or last substantially reworded); `NNNNN` is a sequence number, unique across `TODO/` and `DONE/`. A number is never reused.
- Format:

~~~markdown
# TITLE

created
: YYYYMMDD

DESCRIPTION
~~~

## Management

- **Create** a todo: `./addTodo.sh [wip|easy|important|longterm|maybe]` (default: `easy`). Do not pick the number by hand. The script prints the name of the new file, which you then fill in.
- **Close** a todo: `./done.sh <file>` or `./done.sh <number>`. The file is moved to `DONE/` as `doneYYYYMMDD-NNNNN.md` (closure date, same number), and a `closed` field is added. When given a number, the script asks for confirmation.
- The file must be tracked by git before calling `done.sh` (which uses `git mv`). The script stages the result but does not commit.
- **Change the status** of a todo: move the file to the relevant folder, keeping its number.
- **Drop** a todo (or supersede it): delete the file; we keep no archive of abandoned tasks.
