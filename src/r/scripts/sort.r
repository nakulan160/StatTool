df <- read.csv(file="/home/ibab/Downloads/MROP/stattool_vec_copy_nakulan/Rscripts_tempFiles/temp_table.csv", header=TRUE, check.names=FALSE, stringsAsFactors=FALSE)
ord <- order(df[["chromosome"]], df[["gene"]], df[["expression"]], decreasing=FALSE, na.last=TRUE)
dsub <- df[ord, , drop=FALSE]
write.csv(dsub, file="/home/ibab/Downloads/MROP/stattool_vec_copy_nakulan/Rscripts_tempFiles/filtered_outfile.csv", row.names=FALSE, na="")
