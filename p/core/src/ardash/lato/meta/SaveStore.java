package ardash.lato.meta;

/**
 * Where the save lives. Reading a stored value that is damaged (not a number, wrong type) may throw;
 * {@link SaveSchema} treats that as corrupt. Pure Java, so the rules around it run in logic-test.
 */
public interface SaveStore {
	boolean has(String key);

	int readInt(String key);

	long readLong(String key);

	void writeInt(String key, int value);

	void writeLong(String key, long value);

	void flush();
}
