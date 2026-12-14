package document;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * TEMPLATE METHOD PATTERN (abstract class).
 * generate() is the final template: loadData -> buildHeader -> buildBody -> buildFooter -> export.
 * loadData and buildBody are abstract steps; buildFooter is an optional hook.
 */
public abstract class DocumentGenerator {

    protected static final String LINE = "----------------------------------------------";

    protected String title;
    protected StringBuilder content = new StringBuilder();

    protected DocumentGenerator(String title) {
        this.title = title;
    }

    /** The template method - subclasses cannot change the order of the steps. */
    public final String generate() {
        content = new StringBuilder();
        loadData();
        buildHeader();
        buildBody();
        buildFooter();
        return export();
    }

    protected abstract void loadData();

    protected void buildHeader() {
        content.append(LINE).append('\n')
               .append("ZAKAT MISR - ").append(title.toUpperCase()).append('\n')
               .append(LINE).append('\n');
    }

    protected abstract void buildBody();

    /** Hook - default footer; subclasses may override. */
    protected void buildFooter() {
        content.append(LINE).append('\n')
               .append("Issued ").append(fmt(new Date())).append(" - thank you for supporting Zakat Misr.");
    }

    protected String export() {
        return content.toString();
    }

    protected void line(String label, Object value) {
        content.append(String.format("%-12s: %s%n", label, value));
    }

    protected static String fmt(Date d) {
        return d == null ? "" : new SimpleDateFormat("yyyy-MM-dd HH:mm").format(d);
    }

    protected static String money(double v) {
        return String.format("%,.2f EGP", v);
    }
}
