args <- commandArgs(trailingOnly=TRUE)
input_file <- args[1]
output_file <- args[2]
missing_values <- c('', 'NA', 'N/A', 'NaN', 'null', 'NULL')
target_names <- c('control1', 'control2', 'control3', 'control5')
numeric_names <- c('control1', 'control2', 'control3', 'control4', 'control5', 'control6', 'control7', 'control8', 'treatment1', 'treatment2', 'treatment3', 'treatment4', 'treatment5', 'treatment6', 'treatment7')
if (!requireNamespace('mice', quietly=TRUE)) {
  stop("Required R package 'mice' is not installed. Install it in R, then run this option again.", call.=FALSE)
}
data <- read.csv(input_file, header=TRUE, check.names=FALSE, stringsAsFactors=FALSE, na.strings=missing_values)
for (nm in numeric_names) {
  data[[nm]] <- suppressWarnings(as.numeric(data[[nm]]))
}
work <- data[, numeric_names, drop=FALSE]
if (ncol(work) < 2) {
  stop("MICE imputation requires at least two numeric columns.", call.=FALSE)
}
if (!any(is.na(work[, target_names, drop=FALSE]))) {
  write.csv(data, file=output_file, row.names=FALSE, na='')
  quit(save='no', status=0)
}
method <- rep('pmm', ncol(work))
names(method) <- colnames(work)
method[colSums(is.na(work)) == 0] <- ''
predictor <- mice::make.predictorMatrix(work)
diag(predictor) <- 0
imp <- mice::mice(work, m=1, maxit=5, method=method, predictorMatrix=predictor, seed=123, printFlag=FALSE)
completed <- mice::complete(imp, 1)
data[, target_names] <- completed[, target_names]
if (any(is.na(data[, target_names, drop=FALSE]))) {
  stop("The R package finished, but some selected missing values remain. Check whether enough complete numeric neighbours/predictors are available.", call.=FALSE)
}
write.csv(data, file=output_file, row.names=FALSE, na='')
