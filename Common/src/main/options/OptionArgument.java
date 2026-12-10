package main.options;

//-----------------------------------------------------------------------------

/**
 * Record of an option argument, which may be named.
 * @author cambolbro
 */
public class OptionArgument
{
	/** Optional name in definition. Format is: name:<expression>. */
	private final String name;

	/** This argument's expression to expand in the game description. */ 
	private final String expression;

	/** Offset of the expression in the (option ...) clause it was defined in, or -1 if unknown. */
	private final int offset;
		
	//------------------------------------------------------------------------

	public OptionArgument(final String name, final String expression)
	{
		this(name, expression, -1);
	}

	public OptionArgument(final String name, final String expression, final int offset)
	{
		this.name       = (name == null) ? null : new String(name);
		this.expression = new String(expression);
		this.offset     = offset;
	}
	
	//------------------------------------------------------------------------
	
	public String name()
	{
		return name;
	}

	public String expression()
	{
		return expression;
	}

	/**
	 * @return Offset of the expression within the text of the (option ...) clause
	 *         that defined it, or -1 if unknown.
	 */
	public int offset()
	{
		return offset;
	}
	
	//------------------------------------------------------------------------

	@Override
	public String toString()
	{
		final StringBuilder sb = new StringBuilder();
		if (name != null)
			sb.append(name + ":");
		sb.append("<" + expression + ">");
		return sb.toString();
	}
	
	//------------------------------------------------------------------------
	
}
