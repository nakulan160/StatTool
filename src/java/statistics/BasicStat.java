package statistics;

import java.util.ArrayList;

/*
 * BasicStat class
 *
 * This class contains methods for calculating basic statistical
 * quantities such as sum, mean, variance, standard deviation,
 * skewness, kurtosis, median, percentiles, minimum and maximum.
 *
 * The methods accept ArrayList objects containing Number types,
 * including Integer, Float and Double.
 */
public class BasicStat {

    // Class constructor
    public BasicStat() {
        // No initialization is currently required.
    }

    /*
     * HeapSort is retained from the original implementation.
     * It is used by median(), percentile() and minmax().
     */
    public static class HeapSort {

        public <T extends Number> void swap(
                ArrayList<T> a,
                int i,
                int j
        ) {

            T tmp = a.get(j);
            a.set(j, a.get(i));
            a.set(i, tmp);
        }

        public <T extends Number> void siftDown(
                ArrayList<T> a,
                int start,
                int end
        ) {

            int root = start;

            while (root * 2 + 1 <= end) {

                int child = root * 2 + 1;

                /*
                 * If the child has a sibling and the child's value
                 * is smaller than its sibling, use the sibling.
                 */
                if (
                        child < end
                        && a.get(child).doubleValue()
                        < a.get(child + 1).doubleValue()
                ) {
                    child++;
                }

                if (
                        a.get(root).doubleValue()
                        < a.get(child).doubleValue()
                ) {

                    swap(a, root, child);
                    root = child;

                } else {
                    return;
                }
            }
        }

        public <T extends Number> void heapify(
                ArrayList<T> a
        ) {

            for (
                    int start = a.size() / 2 - 1;
                    start >= 0;
                    start--
            ) {
                siftDown(
                        a,
                        start,
                        a.size() - 1
                );
            }
        }

        public <T extends Number> void heapSort(
                ArrayList<T> a
        ) {

            heapify(a);

            for (
                    int end = a.size() - 1;
                    end > 0;
                    end--
            ) {

                swap(a, end, 0);
                siftDown(a, 0, end - 1);
            }
        }
    }

    /*
     * Returns the sum of the supplied values.
     *
     * An empty list has a sum of zero.
     */
    public static <T extends Number> double sum(
            ArrayList<T> x
    ) {

        validateDataList(x, 0, "sum");

        double total = 0.0;

        for (int i = 0; i < x.size(); i++) {
            total =
                    total
                    + x.get(i).doubleValue();
        }

        return total;
    }

    /*
     * Returns the arithmetic mean.
     */
    public static <T extends Number> double mean(
            ArrayList<T> x
    ) {

        validateDataList(x, 1, "mean");

        double total = 0.0;

        for (int i = 0; i < x.size(); i++) {
            total =
                    total
                    + x.get(i).doubleValue();
        }

        double amean =
                total / x.size();

        return amean;
    }

    /*
     * Returns the sample variance.
     *
     * The denominator is n - 1 because the mean is estimated
     * from the supplied sample.
     */
    public static <T extends Number> double variance(
            ArrayList<T> x
    ) {

        validateDataList(x, 2, "sample variance");

        double xmean = mean(x);

        double sumsq = 0.0;

        for (int i = 0; i < x.size(); i++) {

            double diff =
                    x.get(i).doubleValue()
                    - xmean;

            sumsq =
                    sumsq
                    + diff * diff;
        }

        double var =
                sumsq / (x.size() - 1);

        return var;
    }

    /*
     * Returns the sample standard deviation.
     */
    public static <T extends Number> double standev(
            ArrayList<T> x
    ) {

        return Math.sqrt(variance(x));
    }

    /*
     * Returns skewness using the calculation retained from the
     * original implementation.
     */
    public static <T extends Number> double skewness(
            ArrayList<T> x
    ) {

        validateDataList(x, 2, "skewness");

        double xmean = mean(x);
        double sig = standev(x);

        /*
         * Skewness is undefined when every value is identical.
         */
        if (sig == 0.0) {
            return Double.NaN;
        }

        double sumcube = 0.0;

        for (int i = 0; i < x.size(); i++) {

            double diff =
                    x.get(i).doubleValue()
                    - xmean;

            sumcube =
                    sumcube
                    + diff * diff * diff;
        }

        double third_moment =
                sumcube / x.size();

        double skew =
                third_moment
                / (sig * sig * sig);

        return skew;
    }

    /*
     * Returns kurtosis using the calculation retained from the
     * original implementation.
     *
     * The original method name "curtosis" is preserved because
     * other project files may call it.
     */
    public static <T extends Number> double curtosis(
            ArrayList<T> x
    ) {

        validateDataList(x, 2, "kurtosis");

        double xmean = mean(x);
        double sig = standev(x);

        /*
         * Kurtosis is undefined when every value is identical.
         */
        if (sig == 0.0) {
            return Double.NaN;
        }

        double sumfourth = 0.0;

        for (int i = 0; i < x.size(); i++) {

            double diff =
                    x.get(i).doubleValue()
                    - xmean;

            sumfourth =
                    sumfourth
                    + diff * diff * diff * diff;
        }

        double fourth_moment =
                sumfourth / x.size();

        double curt =
                fourth_moment
                / (sig * sig * sig * sig);

        return curt;
    }

    /*
     * Returns the median value.
     */
    public static <T extends Number> double median(
            ArrayList<T> x
    ) {

        validateDataList(x, 1, "median");

        HeapSort h = new HeapSort();

        /*
         * Create a copy so that the original input list is not
         * modified by sorting.
         */
        ArrayList<T> lis =
                new ArrayList<T>(x);

        h.heapSort(lis);

        double fmed;
        int n = lis.size();

        /*
         * Java list indices begin at zero.
         *
         * The original implementation used (n + 1) / 2 and
         * n / 2 + 1, which caused IndexOutOfBoundsException.
         */
        if (n % 2 != 0) {

            fmed =
                    lis.get(n / 2)
                            .doubleValue();

        } else {

            double lower =
                    lis.get(n / 2 - 1)
                            .doubleValue();

            double upper =
                    lis.get(n / 2)
                            .doubleValue();

            fmed =
                    (lower + upper) / 2.0;
        }

        return fmed;
    }

    /*
     * Finds the minimum and maximum values.
     *
     * The output list contains:
     *
     * mm[0] = minimum
     * mm[1] = maximum
     */
    public static <T extends Number> void minmax(
            ArrayList<T> x,
            ArrayList<T> mm
    ) {

        validateDataList(x, 1, "minimum and maximum");

        if (mm == null) {
            throw new IllegalArgumentException(
                    "The minimum/maximum output list "
                            + "cannot be null."
            );
        }

        HeapSort h = new HeapSort();

        /*
         * Sort a copy so that the original input order is preserved.
         */
        ArrayList<T> lis =
                new ArrayList<T>(x);

        h.heapSort(lis);

        /*
         * The method promises a two-element result, so clear any
         * previous contents first.
         */
        mm.clear();

        mm.add(lis.get(0));
        mm.add(lis.get(lis.size() - 1));
    }

    /*
     * Returns the requested percentile.
     *
     * The original n + 1 percentile method is retained, but the
     * array indices are corrected for Java's zero-based indexing.
     *
     * p must be between 0 and 100.
     */
    public static <T extends Number> double percentile(
            ArrayList<T> x,
            double p
    ) {

        validateDataList(x, 1, "percentile");

        if (
                Double.isNaN(p)
                || Double.isInfinite(p)
                || p < 0.0
                || p > 100.0
        ) {
            throw new IllegalArgumentException(
                    "Percentile must be between 0 and 100."
            );
        }

        HeapSort h = new HeapSort();

        ArrayList<T> lis =
                new ArrayList<T>(x);

        h.heapSort(lis);

        int n = lis.size();

        /*
         * A one-value list has the same value at every percentile.
         */
        if (n == 1) {
            return lis.get(0).doubleValue();
        }

        /*
         * Explicit handling for the lower and upper boundaries.
         */
        if (p == 0.0) {
            return lis.get(0).doubleValue();
        }

        if (p == 100.0) {
            return lis.get(n - 1).doubleValue();
        }

        double pos =
                p * (n + 1) / 100.0;

        /*
         * Positions at or below the first observation return the
         * smallest value.
         */
        if (pos <= 1.0) {
            return lis.get(0).doubleValue();
        }

        /*
         * Positions at or above the final observation return the
         * largest value.
         */
        if (pos >= n) {
            return lis.get(n - 1).doubleValue();
        }

        double floorPosition =
                Math.floor(pos);

        double diff =
                pos - floorPosition;

        /*
         * Convert the one-based percentile position to zero-based
         * Java list indices.
         */
        int lowerIndex =
                (int) floorPosition - 1;

        int upperIndex =
                lowerIndex + 1;

        double lower =
                lis.get(lowerIndex)
                        .doubleValue();

        double upper =
                lis.get(upperIndex)
                        .doubleValue();

        double anum =
                lower
                + diff * (upper - lower);

        return anum;
    }

    /*
     * Computes all basic statistical quantities in one call.
     *
     * The output list contains:
     *
     * xstat[0]  = sum
     * xstat[1]  = mean
     * xstat[2]  = sample variance
     * xstat[3]  = sample standard deviation
     * xstat[4]  = skewness
     * xstat[5]  = kurtosis
     * xstat[6]  = minimum
     * xstat[7]  = first quartile
     * xstat[8]  = median
     * xstat[9]  = third quartile
     * xstat[10] = maximum
     */
    public static <T extends Number> void vitalStatistics(
            ArrayList<T> x,
            ArrayList<Double> xstat
    ) {

        validateDataList(
                x,
                2,
                "vital statistics"
        );

        if (xstat == null) {
            throw new IllegalArgumentException(
                    "The statistics output list cannot be null."
            );
        }

        /*
         * The method promises exactly eleven results.
         */
        xstat.clear();

        double xsum = 0.0;
        int xnum = x.size();

        for (int i = 0; i < xnum; i++) {
            xsum =
                    xsum
                    + x.get(i).doubleValue();
        }

        double xmean =
                xsum / xnum;

        double sumsquare = 0.0;
        double sumcube = 0.0;
        double sumfourth = 0.0;

        for (int i = 0; i < xnum; i++) {

            double diff =
                    x.get(i).doubleValue()
                    - xmean;

            sumsquare =
                    sumsquare
                    + diff * diff;

            sumcube =
                    sumcube
                    + diff * diff * diff;

            sumfourth =
                    sumfourth
                    + diff * diff * diff * diff;
        }

        double xvar =
                sumsquare / (xnum - 1);

        double xstandev =
                Math.sqrt(xvar);

        double third_moment =
                sumcube / xnum;

        double fourth_moment =
                sumfourth / xnum;

        double xskew;
        double xcurt;

        if (xstandev == 0.0) {

            xskew = Double.NaN;
            xcurt = Double.NaN;

        } else {

            xskew =
                    third_moment
                    / (
                        xstandev
                        * xstandev
                        * xstandev
                    );

            xcurt =
                    fourth_moment
                    / (
                        xstandev
                        * xstandev
                        * xstandev
                        * xstandev
                    );
        }

        double xmedian =
                median(x);

        double xfirstQ =
                percentile(x, 25.0);

        double xthirdQ =
                percentile(x, 75.0);

        ArrayList<T> xarl =
                new ArrayList<T>();

        minmax(x, xarl);

        double xmin =
                xarl.get(0).doubleValue();

        double xmax =
                xarl.get(1).doubleValue();

        xstat.add(xsum);
        xstat.add(xmean);
        xstat.add(xvar);
        xstat.add(xstandev);
        xstat.add(xskew);
        xstat.add(xcurt);
        xstat.add(xmin);
        xstat.add(xfirstQ);
        xstat.add(xmedian);
        xstat.add(xthirdQ);
        xstat.add(xmax);
    }

    /*
     * Validates statistical input data.
     */
    private static <T extends Number> void validateDataList(
            ArrayList<T> x,
            int minimumSize,
            String operation
    ) {

        if (x == null) {
            throw new IllegalArgumentException(
                    "The data list for "
                            + operation
                            + " cannot be null."
            );
        }

        if (x.size() < minimumSize) {
            throw new IllegalArgumentException(
                    "At least "
                            + minimumSize
                            + " value(s) are required for "
                            + operation
                            + "."
            );
        }

        for (int i = 0; i < x.size(); i++) {

            T value = x.get(i);

            if (value == null) {
                throw new IllegalArgumentException(
                        "The data contains a null value "
                                + "at index "
                                + i
                                + "."
                );
            }

            double numericValue =
                    value.doubleValue();

            if (
                    Double.isNaN(numericValue)
                    || Double.isInfinite(numericValue)
            ) {
                throw new IllegalArgumentException(
                        "The data contains a non-finite value "
                                + "at index "
                                + i
                                + "."
                );
            }
        }
    }
}