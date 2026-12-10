package main.grammar;

import java.util.Arrays;

import main.grammar.SourceLocation.Expansion;

/**
 * Immutable string that remembers, for each character, its offset in the raw
 * game description and the define/option expansion (if any) that produced it.
 *
 * Used by the Expander so that errors in the expanded description can be
 * reported at their position in the .lud file.
 *
 * Locations are stored as runs (pieces of text copied from one place), so the
 * cost of editing is mostly the cost of copying the text itself.
 *
 * @author Ludii contributors
 */
public final class SourceString
{
	private final String text;

	// Runs, in text order. Run i covers text from start[i] to start[i+1] (or the end).
	private final int numRuns;
	private final int[] start;        // index in text of the first char of the run
	private final int[] raw;          // raw offset of the first char of the run, or -1 if none
	private final boolean[] step;     // true if raw offsets go up by one per char, false if all chars share raw[i]
	private final Expansion[] exp;    // expansion that produced the run, null if written directly

	private static final SourceString EMPTY = new Builder(0).build();

	//-------------------------------------------------------------------------

	private SourceString(final String text, final int numRuns, final int[] start, final int[] raw, final boolean[] step, final Expansion[] exp)
	{
		this.text = text;
		this.numRuns = numRuns;
		this.start = start;
		this.raw = raw;
		this.step = step;
		this.exp = exp;
	}

	/** @return The raw game text, where every character is at its own position. */
	public static SourceString of(final String rawText)
	{
		final Builder b = new Builder(rawText.length());
		b.append(rawText, 0, rawText.length(), 0, true, null);
		return b.build();
	}

	/** @return Text with no known location (location() returns null). */
	public static SourceString withoutLocations(final String text)
	{
		return generated(text, -1, null);
	}

	/** @return Generated text whose characters all have the given location. */
	public static SourceString generated(final String text, final int rawOffset, final Expansion expansion)
	{
		final Builder b = new Builder(text.length());
		b.append(text, 0, text.length(), rawOffset, false, expansion);
		return b.build();
	}

	/** @return Generated text that has the same location as character c of this string. */
	public SourceString generatedAt(final String newText, final int c)
	{
		if (c < 0 || c >= text.length())
			return generated(newText, -1, null);
		final int run = runOf(c);
		return generated(newText, rawAt(run, c), exp[run]);
	}

	/** @return This text as produced by the given expansion (e.g. a define body at a call site). */
	public SourceString expandedBy(final Expansion expansion)
	{
		final Expansion[] e = new Expansion[numRuns];
		Arrays.fill(e, expansion);
		return new SourceString(text, numRuns, start, raw, step, e);
	}

	//-------------------------------------------------------------------------

	public String text()
	{
		return text;
	}

	@Override
	public String toString()
	{
		return text;
	}

	public int length()
	{
		return text.length();
	}

	public char charAt(final int c)
	{
		return text.charAt(c);
	}

	public boolean isEmpty()
	{
		return text.isEmpty();
	}

	public boolean contains(final String str)
	{
		return text.contains(str);
	}

	public int indexOf(final String str)
	{
		return text.indexOf(str);
	}

	public int indexOf(final String str, final int from)
	{
		return text.indexOf(str, from);
	}

	//-------------------------------------------------------------------------

	/** @return Index of the run containing text index c. */
	private int runOf(final int c)
	{
		int lo = 0;
		int hi = numRuns - 1;
		while (lo < hi)
		{
			final int mid = (lo + hi + 1) >>> 1;
			if (start[mid] <= c)
				lo = mid;
			else
				hi = mid - 1;
		}
		return lo;
	}

	/** @return Raw offset of text index c, which is in the given run. */
	private int rawAt(final int run, final int c)
	{
		if (raw[run] < 0)
			return -1;
		return step[run] ? raw[run] + (c - start[run]) : raw[run];
	}

	/** @return Location of character c (clamped to the string), or null if not known. */
	public SourceLocation location(final int c)
	{
		if (text.isEmpty())
			return null;
		final int n = Math.max(0, Math.min(c, text.length() - 1));
		final int run = runOf(n);
		final int r = rawAt(run, n);
		if (r < 0 && exp[run] == null)
			return null;
		return new SourceLocation(r, r < 0 ? -1 : r + 1, exp[run]);
	}

	/**
	 * @return Location of characters from..to-1. If they did not come from one
	 *         contiguous piece of raw text, this is the location of the first one.
	 */
	public SourceLocation location(final int from, final int to)
	{
		final SourceLocation first = location(from);
		if (first == null || first.start() < 0 || to - 1 <= from || to > text.length())
			return first;
		final int lastRun = runOf(to - 1);
		final int last = rawAt(lastRun, to - 1);
		if (exp[lastRun] != first.expansion() || last < first.start())
			return first;
		return new SourceLocation(first.start(), last + 1, first.expansion());
	}

	//-------------------------------------------------------------------------

	public SourceString substring(final int from)
	{
		return substring(from, text.length());
	}

	public SourceString substring(final int from, final int to)
	{
		if (from == 0 && to == text.length())
			return this;
		final Builder b = new Builder(to - from);
		b.append(this, from, to);
		return b.build();
	}

	/** @return This string with characters from..to-1 replaced by the given text. */
	public SourceString replace(final int from, final int to, final SourceString with)
	{
		final Builder b = new Builder(text.length() - (to - from) + with.length());
		b.append(this, 0, from);
		b.append(with, 0, with.length());
		b.append(this, to, text.length());
		return b.build();
	}

	/**
	 * @param indices Ascending indices of the characters to keep.
	 * @param count   Number of indices to use.
	 * @return The string made of those characters of this string.
	 */
	public SourceString select(final int[] indices, final int count)
	{
		final Builder b = new Builder(count);
		int n = 0;
		while (n < count)
		{
			// Append consecutive indices together
			int m = n + 1;
			while (m < count && indices[m] == indices[m - 1] + 1)
				m++;
			b.append(this, indices[n], indices[m - 1] + 1);
			n = m;
		}
		return b.build();
	}

	/** @return This string without characters from..to-1. */
	public SourceString delete(final int from, final int to)
	{
		return replace(from, to, EMPTY);
	}

	public static SourceString concat(final SourceString... parts)
	{
		int len = 0;
		for (final SourceString part : parts)
			len += part.length();

		final Builder b = new Builder(len);
		for (final SourceString part : parts)
			b.append(part, 0, part.length());
		return b.build();
	}

	/** Same as String.trim(). */
	public SourceString trim()
	{
		int a = 0;
		int b = text.length();
		while (a < b && text.charAt(a) <= ' ')
			a++;
		while (b > a && text.charAt(b - 1) <= ' ')
			b--;
		return substring(a, b);
	}

	/** Same as String.replace(str, ""). */
	public SourceString remove(final String str)
	{
		return removeFromMatches(str, 0, str.length());
	}

	/**
	 * Removes characters from..to-1 of each occurrence of str (scanning left to
	 * right, non-overlapping), e.g. removeFromMatches(" )", 0, 1) is the same as
	 * String.replace(" )", ")").
	 */
	public SourceString removeFromMatches(final String str, final int from, final int to)
	{
		int c = text.indexOf(str);
		if (c < 0)
			return this;

		final Builder b = new Builder(text.length());
		int kept = 0;  // text before this has been appended
		while (c >= 0)
		{
			b.append(this, kept, c + from);
			kept = c + to;
			c = text.indexOf(str, c + str.length());
		}
		b.append(this, kept, text.length());
		return b.build();
	}

	/** Replaces '\n', '\r' and '\t' with spaces, then collapses runs of spaces to one. */
	public SourceString collapseWhitespace()
	{
		final Builder b = new Builder(text.length());
		int c = 0;
		while (c < text.length())
		{
			final char ch = text.charAt(c);
			if (ch == ' ' || ch == '\n' || ch == '\r' || ch == '\t')
			{
				if (!b.endsWithSpace())
					b.append(" ", 0, 1, rawAt(runOf(c), c), false, exp[runOf(c)]);
				c++;
				continue;
			}
			int cc = c + 1;
			while (cc < text.length() && " \n\r\t".indexOf(text.charAt(cc)) < 0)
				cc++;
			b.append(this, c, cc);
			c = cc;
		}
		return b.build();
	}

	//-------------------------------------------------------------------------

	/** Builds a SourceString from pieces, merging runs where possible. */
	private static final class Builder
	{
		private final StringBuilder sb;
		private int n = 0;
		private int[] start = new int[8];
		private int[] raw = new int[8];
		private boolean[] step = new boolean[8];
		private Expansion[] exp = new Expansion[8];

		Builder(final int capacity)
		{
			sb = new StringBuilder(capacity);
		}

		boolean endsWithSpace()
		{
			return sb.length() > 0 && sb.charAt(sb.length() - 1) == ' ';
		}

		/** Appends characters from..to-1 of src, with their locations. */
		void append(final SourceString src, final int from, final int to)
		{
			if (to <= from)
				return;
			int run = src.runOf(from);
			int c = from;
			while (c < to)
			{
				final int runEnd = (run + 1 < src.numRuns) ? src.start[run + 1] : src.text.length();
				final int end = Math.min(to, runEnd);
				append(src.text, c, end, src.rawAt(run, c), src.step[run], src.exp[run]);
				c = end;
				run++;
			}
		}

		/** Appends text[from..to-1], whose first char is at raw offset r. */
		void append(final CharSequence text, final int from, final int to, final int r, final boolean isStep, final Expansion e)
		{
			if (to <= from)
				return;
			final int pos = sb.length();
			sb.append(text, from, to);

			final boolean newStep = isStep && r >= 0;
			final boolean single = (to - from == 1);
			if (n > 0 && exp[n - 1] == e)
			{
				// Try to extend the last run
				final int lastLen = pos - start[n - 1];
				final boolean lastSingle = (lastLen == 1);
				if (raw[n - 1] < 0 && r < 0)
					return;
				if (raw[n - 1] >= 0 && r >= 0)
				{
					final int lastRaw = step[n - 1] ? raw[n - 1] + lastLen - 1 : raw[n - 1];
					if ((step[n - 1] || lastSingle) && (newStep || single) && r == lastRaw + 1)
					{
						step[n - 1] = true;
						return;
					}
					if ((!step[n - 1] || lastSingle) && (!newStep || single) && r == raw[n - 1])
					{
						step[n - 1] = false;
						return;
					}
				}
			}

			if (n == start.length)
			{
				start = Arrays.copyOf(start, n * 2);
				raw = Arrays.copyOf(raw, n * 2);
				step = Arrays.copyOf(step, n * 2);
				exp = Arrays.copyOf(exp, n * 2);
			}
			start[n] = pos;
			raw[n] = r < 0 ? -1 : r;
			step[n] = newStep;
			exp[n] = e;
			n++;
		}

		SourceString build()
		{
			return new SourceString(sb.toString(), n, start, raw, step, exp);
		}
	}
}
