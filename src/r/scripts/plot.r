options(warn=1)
data <- read.csv("/home/ibab/Downloads/MROP/stattool_vec_copy_nakulan/Rscripts_tempFiles/temp_table.csv", check.names=FALSE, stringsAsFactors=FALSE, na.strings=c("", "NA", "NaN", "null"))
png(filename="/home/ibab/Downloads/MROP/stattool_vec_copy_nakulan/Rscripts_tempFiles/plot_output.png", width=700, height=550, res=110)
plot_error <- tryCatch({
par(mfrow=c(1,1))
local({
x <- suppressWarnings(as.numeric(data[["control2"]]))
y <- suppressWarnings(as.numeric(data[["control3"]]))
keep <- is.finite(x) & is.finite(y)
keep <- keep & y > 0
x <- x[keep]
y <- y[keep]
if (length(x) == 0) stop("The selected XY columns contain no usable paired numeric values.")
par(family="sans")
plot(x, y, type="o", pch=16, cex=3.0, lty=4, lwd=3.0, col="green", xlab="one", ylab="two", main="This is main title", log="y", cex.lab=1.0833333333333333, cex.main=1.0833333333333333, font.lab=2, font.main=2, col.lab="green", col.main="green")
})
NULL
}, error=function(e) conditionMessage(e))
dev.off()
if (!is.null(plot_error)) stop(plot_error, call.=FALSE)
