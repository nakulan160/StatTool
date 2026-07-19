## Simulate table data for testing stattool

## Column with names
gene_name = paste("gene-",1:200,sep="")

chromosome_names = c(paste("Chr",1:22,sep=""), "ChrX","ChrY")

chromosome = sample(chromosome_names, 200, replace=TRUE)

control_mean = 170
control_sd = 17

treatment_mean = 173
treatment_sd = 17

control1 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)
control2 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)
control3 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)
control4 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)
control5 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)
control6 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)
control7 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)
control8 = round(rnorm(200, mean=control_mean, sd=control_sd), digits=1)

treatment1 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)
treatment2 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)
treatment3 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)
treatment4 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)
treatment5 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)
treatment6 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)
treatment7 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)
treatment8 = round(rnorm(200, mean=treatment_mean, sd=treatment_sd), digits=1)

df = data.frame(gene_name, chromosome, control1, control2, control3, control4, control5, control6,
	       control7, control8, treatment1, treatment2, treatment3, treatment4, treatment5,
	       treatment6, treatment7)

write.csv(df, file="table_data.csv", row.names=FALSE)

write.table(df, file="table_data.txt", row.names=FALSE)







