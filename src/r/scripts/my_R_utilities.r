## R functions used by Stattool


# Function for removing NA values from a vector.
remove_na = function(x) {
    x[!is.na(x)]
}


# Function for arithmetic mean.
arithmetic_mean = function(x) {

    x = remove_na(x)

    if (length(x) == 0) {
        return(NA_real_)
    }

    avg = mean(x)
    return(avg)
}


# Function for median.
med = function(x) {

    x = remove_na(x)

    if (length(x) == 0) {
        return(NA_real_)
    }

    medx = median(x)
    return(medx)
}


# Function for geometric mean.
geometric_mean = function(x) {

    x = remove_na(x)

    if (length(x) == 0) {
        return(NA_real_)
    }

    # The geometric mean is defined only for positive values.
    if (any(x <= 0)) {
        return(NA_real_)
    }

    geom = exp(mean(log(x)))
    return(geom)
}


# Function for harmonic mean.
harmonic_mean = function(x) {

    x = remove_na(x)

    if (length(x) == 0) {
        return(NA_real_)
    }

    # Division by zero is undefined for the harmonic mean.
    if (any(x == 0)) {
        return(NA_real_)
    }

    harmean = 1 / mean(1 / x)
    return(harmean)
}


# Function to get minimum.
minimum = function(x) {

    x = remove_na(x)

    if (length(x) == 0) {
        return(NA_real_)
    }

    mini = min(x)
    return(mini)
}


# Function to get maximum.
maximum = function(x) {

    x = remove_na(x)

    if (length(x) == 0) {
        return(NA_real_)
    }

    maxi = max(x)
    return(maxi)
}