package actions;

import javax.swing.JTextPane;

/*
 * Adds instructions and examples to the subset-table help window.
 */
public class setTextForSubsetTableHelp {

    private String HTMLtext;

    public setTextForSubsetTableHelp(JTextPane textPane) {

        if (textPane == null) {
            return;
        }

        HTMLtext =
                "<html>"
                + "<body style='font-family:sans-serif; padding:10px;'>"

                + "<h3>Filtering command examples</h3>"

                + "<p>"
                + "Assume that <b>control1</b> and "
                + "<b>control2</b> are numeric columns, and "
                + "<b>chromosome</b> is a text column."
                + "</p>"

                + "<ol>"

                + "<li>"
                + "Rows where control1 is greater than 100:<br>"
                + "<b>control1 &gt; 100</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is greater than or equal to 100:<br>"
                + "<b>control1 &gt;= 100</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is less than 100:<br>"
                + "<b>control1 &lt; 100</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is less than or equal to 100:<br>"
                + "<b>control1 &lt;= 100</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is equal to 100:<br>"
                + "<b>control1 == 100</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is not equal to 100:<br>"
                + "<b>control1 != 100</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is between 100 and 200:<br>"
                + "<b>(control1 &gt; 100) "
                + "&amp; (control1 &lt; 200)</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is less than 100 and "
                + "control2 is greater than 120:<br>"
                + "<b>(control1 &lt; 100) "
                + "&amp; (control2 &gt; 120)</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where control1 is less than 100 or "
                + "control2 is less than 100:<br>"
                + "<b>(control1 &lt; 100) "
                + "| (control2 &lt; 100)</b>"
                + "</li><br>"

                + "<li>"
                + "Rows where chromosome is Chr1:<br>"
                + "<b>chromosome == &quot;Chr1&quot;</b>"
                + "</li>"

                + "</ol>"

                + "<p><b>Important:</b> Column names must match "
                + "the table headers exactly.</p>"

                + "<p>"
                + "Use <b>&amp;</b> for AND and "
                + "<b>|</b> for OR."
                + "</p>"

                + "</body>"
                + "</html>";

        textPane.setContentType("text/html");
        textPane.setEditable(false);
        textPane.setText(HTMLtext);
        textPane.setCaretPosition(0);
    }
}