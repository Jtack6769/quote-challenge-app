# Adding quotes

All quotes are in `src/data/quotes.json`. Edit it on GitHub (pencil icon), add a new block inside the [ ], commit, and the live site updates in a couple of minutes.

Copy this and change the values. Put a comma between blocks.

```json
{
  "id": "mov-99",
  "quote": "There's no place like home.",
  "category": "Movies",
  "subCategory": "Movies",
  "show": "The Wizard of Oz",
  "showAliases": ["Wizard of Oz"],
  "character": "Dorothy Gale",
  "characterAliases": ["Dorothy"],
  "year": "1939",
  "difficulty": "Easy",
  "contextLine": "Optional hint line"
}
```

- `id`: must be unique.
- `category`: "Movies" or "Television".
- `subCategory`: "Movies", "Sitcoms", "Daytime TV", "Cartoons", or "Drama & Sci-Fi".
- `difficulty`: "Easy", "Medium", "Hard", or "Showstopper".
- `showAliases`, `characterAliases`, `contextLine` are optional.
- If the Actions tab shows a red X after your commit, the JSON has a typo (usually a missing comma or quote).
