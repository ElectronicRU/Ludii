package main.grammar;

import java.util.Objects;

/**
 * Where a piece of the expanded game description came from in the raw .lud text.
 *
 * Offsets are into Description.raw(). Text produced by expanding a define or an
 * option also records that expansion and where it was used, so an error inside
 * a define body can be traced back to each place the define was called.
 *
 * @author Ludii contributors
 */
public final class SourceLocation
{
	/** One define or option expansion. */
	public static final class Expansion
	{
		private final String name;
		private final boolean isOption;
		private final boolean isKnownDefine;
		private final SourceLocation usedAt;

		public Expansion(final String name, final boolean isOption, final boolean isKnownDefine, final SourceLocation usedAt)
		{
			this.name = name;
			this.isOption = isOption;
			this.isKnownDefine = isKnownDefine;
			this.usedAt = usedAt;
		}

		/** Define name in quotes, e.g. "\"Step\"", or option marker, e.g. "<Board:size>". */
		public String name()
		{
			return name;
		}

		public boolean isOption()
		{
			return isOption;
		}

		/** True for defines from Ludii's own library (they have no position in the game file). */
		public boolean isKnownDefine()
		{
			return isKnownDefine;
		}

		/** Where the define was called or the option marker was written. */
		public SourceLocation usedAt()
		{
			return usedAt;
		}

		@Override
		public String toString()
		{
			return (isOption ? "option " : isKnownDefine ? "known define " : "define ") + name;
		}

		@Override
		public boolean equals(final Object other)
		{
			if (!(other instanceof Expansion))
				return false;
			final Expansion e = (Expansion) other;
			return name.equals(e.name) && isOption == e.isOption && Objects.equals(usedAt, e.usedAt);
		}

		@Override
		public int hashCode()
		{
			return Objects.hash(name, Boolean.valueOf(isOption), usedAt);
		}
	}

	//-------------------------------------------------------------------------

	private final int start;
	private final int end;
	private final Expansion expansion;

	/**
	 * @param start     Offset of the first character in the raw text, or -1 if
	 *                  the text has no position of its own (e.g. from a known define).
	 * @param end       Offset after the last character (exclusive).
	 * @param expansion Expansion that produced this text, or null if it was
	 *                  written directly in the game description.
	 */
	public SourceLocation(final int start, final int end, final Expansion expansion)
	{
		this.start = start;
		this.end = Math.max(start, end);
		this.expansion = expansion;
	}

	/** @return Raw offset of the first character, or -1 if none (see resolve()). */
	public int start()
	{
		return start;
	}

	/** @return Raw offset after the last character (exclusive), or -1 if none. */
	public int end()
	{
		return end;
	}

	/** @return The expansion that produced this text, or null. */
	public Expansion expansion()
	{
		return expansion;
	}

	/**
	 * @return This location if it has a position in the raw text, otherwise
	 *         the place where the define or option that produced it was used.
	 */
	public SourceLocation resolve()
	{
		SourceLocation loc = this;
		while (loc.start < 0 && loc.expansion != null)
			loc = loc.expansion.usedAt;
		return loc;
	}

	/** @return 1-based line of the resolved start, or 0 if unknown. */
	public int line(final String raw)
	{
		final int at = resolve().start;
		if (at < 0 || raw == null)
			return 0;
		int line = 1;
		for (int c = 0; c < at && c < raw.length(); c++)
			if (raw.charAt(c) == '\n')
				line++;
		return line;
	}

	@Override
	public String toString()
	{
		return start + ".." + end + (expansion == null ? "" : " in " + expansion + " used at " + expansion.usedAt);
	}

	@Override
	public boolean equals(final Object other)
	{
		if (!(other instanceof SourceLocation))
			return false;
		final SourceLocation loc = (SourceLocation) other;
		return start == loc.start && end == loc.end && Objects.equals(expansion, loc.expansion);
	}

	@Override
	public int hashCode()
	{
		return Objects.hash(Integer.valueOf(start), Integer.valueOf(end), expansion);
	}
}
