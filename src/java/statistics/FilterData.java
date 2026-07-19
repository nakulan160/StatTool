package statistics;

import java.util.ArrayList;

/*
 * Provides methods for filtering numeric data.
 *
 * Each method reads values from x and appends the retained values
 * to xfiltered. The caller should normally provide an empty
 * xfiltered list.
 */
public class FilterData extends BasicStat {

    ///////////////////////////////////////////////////////
    // Class constructor
    public FilterData() {
        // No initialization is currently required.
    }

    ///////////////////////////////////////////////////////
    /*
     * Retains values greater than numval.
     */
    public static <T extends Number> void filterAbove(
            ArrayList<T> x,
            Number numval,
            ArrayList<T> xfiltered
    ) {

        validateSingleLimitInput(
                x,
                numval,
                xfiltered
        );

        double limit = numval.doubleValue();

        for (int i = 0; i < x.size(); i++) {

            T num = x.get(i);

            if (num.doubleValue() > limit) {
                xfiltered.add(num);
            }
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Retains values less than numval.
     */
    public static <T extends Number> void filterBelow(
            ArrayList<T> x,
            Number numval,
            ArrayList<T> xfiltered
    ) {

        validateSingleLimitInput(
                x,
                numval,
                xfiltered
        );

        double limit = numval.doubleValue();

        for (int i = 0; i < x.size(); i++) {

            T num = x.get(i);

            if (num.doubleValue() < limit) {
                xfiltered.add(num);
            }
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Filters values outside the window.
     *
     * Therefore, xfiltered receives values strictly inside:
     *
     * lowvalue < value < highvalue
     *
     * The strict comparisons are retained from the original code.
     */
    public static <T extends Number> void filterOutsideWindow(
            ArrayList<T> x,
            Number lowvalue,
            Number highvalue,
            ArrayList<T> xfiltered
    ) {

        validateWindowInput(
                x,
                lowvalue,
                highvalue,
                xfiltered
        );

        double num1 = lowvalue.doubleValue();
        double num2 = highvalue.doubleValue();

        for (int i = 0; i < x.size(); i++) {

            T num = x.get(i);

            if (
                    num.doubleValue() > num1
                    && num.doubleValue() < num2
            ) {
                xfiltered.add(num);
            }
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Filters values inside the window.
     *
     * Therefore, xfiltered receives values outside the window,
     * including the boundary values:
     *
     * value <= lowvalue OR value >= highvalue
     */
    public static <T extends Number> void filterInsideWindow(
            ArrayList<T> x,
            Number lowvalue,
            Number highvalue,
            ArrayList<T> xfiltered
    ) {

        validateWindowInput(
                x,
                lowvalue,
                highvalue,
                xfiltered
        );

        double num1 = lowvalue.doubleValue();
        double num2 = highvalue.doubleValue();

        for (int i = 0; i < x.size(); i++) {

            T num = x.get(i);

            if (
                    num.doubleValue() <= num1
                    || num.doubleValue() >= num2
            ) {
                xfiltered.add(num);
            }
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Filters values outside the range:
     *
     * mean - numSigma * standard deviation
     * mean + numSigma * standard deviation
     *
     * Therefore, xfiltered receives values strictly inside the
     * calculated range.
     */
    public static <T extends Number> void filterOutsideStanDev(
            ArrayList<T> x,
            Number numSigma,
            ArrayList<T> xfiltered
    ) {

        validateStandardDeviationInput(
                x,
                numSigma,
                xfiltered
        );

        double meanval = mean(x);
        double sigma = standev(x);
        double product =
                numSigma.doubleValue() * sigma;

        double lowval = meanval - product;
        double highval = meanval + product;

        for (int i = 0; i < x.size(); i++) {

            T num = x.get(i);

            if (
                    num.doubleValue() > lowval
                    && num.doubleValue() < highval
            ) {
                xfiltered.add(num);
            }
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Filters values inside the range:
     *
     * mean - numSigma * standard deviation
     * mean + numSigma * standard deviation
     *
     * Therefore, xfiltered receives values outside the range,
     * including boundary values.
     */
    public static <T extends Number> void filterInsideStanDev(
            ArrayList<T> x,
            Number numSigma,
            ArrayList<T> xfiltered
    ) {

        validateStandardDeviationInput(
                x,
                numSigma,
                xfiltered
        );

        double meanval = mean(x);
        double sigma = standev(x);
        double product =
                numSigma.doubleValue() * sigma;

        double lowval = meanval - product;
        double highval = meanval + product;

        for (int i = 0; i < x.size(); i++) {

            T num = x.get(i);

            if (
                    num.doubleValue() <= lowval
                    || num.doubleValue() >= highval
            ) {
                xfiltered.add(num);
            }
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Validates input shared by single-limit filters.
     */
    private static <T extends Number> void validateSingleLimitInput(
            ArrayList<T> x,
            Number numval,
            ArrayList<T> xfiltered
    ) {

        validateLists(x, xfiltered);

        if (numval == null) {
            throw new IllegalArgumentException(
                    "The filtering limit cannot be null."
            );
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Validates input shared by window filters.
     */
    private static <T extends Number> void validateWindowInput(
            ArrayList<T> x,
            Number lowvalue,
            Number highvalue,
            ArrayList<T> xfiltered
    ) {

        validateLists(x, xfiltered);

        if (lowvalue == null || highvalue == null) {
            throw new IllegalArgumentException(
                    "The lower and upper limits cannot be null."
            );
        }

        if (
                lowvalue.doubleValue()
                > highvalue.doubleValue()
        ) {
            throw new IllegalArgumentException(
                    "The lower limit cannot be greater "
                            + "than the upper limit."
            );
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Validates input shared by standard-deviation filters.
     */
    private static <T extends Number>
    void validateStandardDeviationInput(
            ArrayList<T> x,
            Number numSigma,
            ArrayList<T> xfiltered
    ) {

        validateLists(x, xfiltered);

        /*
         * Sample standard deviation requires at least two values.
         */
        if (x.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two values are required "
                            + "for standard-deviation filtering."
            );
        }

        if (numSigma == null) {
            throw new IllegalArgumentException(
                    "The standard-deviation multiplier "
                            + "cannot be null."
            );
        }

        if (numSigma.doubleValue() < 0) {
            throw new IllegalArgumentException(
                    "The standard-deviation multiplier "
                            + "cannot be negative."
            );
        }
    }

    ///////////////////////////////////////////////////////
    /*
     * Validates the input and output lists.
     */
    private static <T extends Number> void validateLists(
            ArrayList<T> x,
            ArrayList<T> xfiltered
    ) {

        if (x == null) {
            throw new IllegalArgumentException(
                    "The input data list cannot be null."
            );
        }

        if (xfiltered == null) {
            throw new IllegalArgumentException(
                    "The filtered output list cannot be null."
            );
        }

        /*
         * Appending values to the same list being traversed would
         * continuously increase its size and produce incorrect
         * behaviour.
         */
        if (x == xfiltered) {
            throw new IllegalArgumentException(
                    "The input list and output list "
                            + "must be different objects."
            );
        }

        for (int i = 0; i < x.size(); i++) {

            if (x.get(i) == null) {
                throw new IllegalArgumentException(
                        "The input data contains a null value "
                                + "at index "
                                + i
                                + "."
                );
            }
        }
    }
}