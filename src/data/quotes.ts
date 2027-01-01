import { QuoteItem } from '../types/game';
// All quotes live in quotes.json next to this file.
// To add quotes: edit src/data/quotes.json on GitHub and commit. The site rebuilds itself.
import quotes from './quotes.json';

export const BUILTIN_QUOTES: QuoteItem[] = quotes as QuoteItem[];
