ALTER TABLE accounts ADD COLUMN restriction_reason VARCHAR(1500);
ALTER TABLE accounts ALTER COLUMN points SET DEFAULT 0;
CREATE TABLE sensitive_terms (term VARCHAR(60) PRIMARY KEY);
INSERT INTO sensitive_terms(term) VALUES ('代考'),('替考'),('考试答案'),('刷单返利'),('校园贷'),('裸贷'),('高利贷'),('出售银行卡'),('出售身份证'),('网络赌博'),('毒品'),('枪支');
