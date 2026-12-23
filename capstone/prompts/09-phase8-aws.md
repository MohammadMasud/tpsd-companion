# Phase 8: AWS deployment

**Agent:** `devops-engineer` (then `security-reviewer`) · **Skills:** `security-review-checklist` · **Output:** `infra/terraform/`, `../.github/workflows/capstone-deploy.yml` · **Tag:** `phase-8-aws`

> Source: Ch 1, Step 6 "Prompt (AWS Deployment)" and the Phase 2 DevOps Agent ("AWS deployment plan using EC2, RDS, S3, and CloudFront", "environment variable strategy").
>
> ⚠️ **Cost warning.** Applying this creates billable AWS resources (RDS, EC2, NAT-free VPC, CloudFront). Use a sandbox account, set a billing alarm, and run `terraform destroy` when you are done. **Nothing in this repo applies infrastructure automatically.**

## Prompt from the book (adapted)
```
Provide step-by-step instructions to deploy this system on AWS:

Requirements:
- Backend on EC2
- PostgreSQL on RDS
- Frontend on S3 + CloudFront
- Environment variables management
- CI/CD using GitHub Actions

Include:
- Commands
- Configuration files
- Security best practices
```

## Stronger version (infrastructure as code)
```
Act as agents/devops-engineer.md. Read docs/architecture.md (AWS topology) and AGENTS.md.
Write Terraform (>= 1.6, aws provider ~> 5.0) in capstone/infra/terraform. Do NOT run apply.
- VPC 10.0.0.0/16, 2 public + 2 private subnets across 2 AZs, IGW, public route table. No NAT gateway (cost);
  the EC2 instance sits in a public subnet with a locked-down security group.
- Security groups: backend SG allows 8080 only from CloudFront's managed prefix list; no SSH (use SSM Session Manager).
  RDS SG allows 5432 only from backend SG.
- RDS PostgreSQL 16, db.t4g.micro, private subnets, not publicly accessible, storage encrypted, password generated
  (random_password) and stored in SSM SecureString.
- SSM parameters: /taskmanager/<env>/{db_url,db_username,db_password,jwt_secret,cors_origins}.
- EC2 (Amazon Linux 2023, t3.small, IMDSv2 required) with an IAM role allowing SSM core, reading /taskmanager/* params,
  and ECR pull. user_data installs Docker, reads SSM params, logs in to ECR, and runs the backend container on 8080
  with the env vars from SSM; a systemd unit or `--restart unless-stopped`.
- ECR repository for the backend image.
- S3 bucket (private, block public access, versioning) + CloudFront distribution with Origin Access Control;
  default behavior → S3 (SPA, 403/404 → /index.html); ordered behavior /api/* → EC2 origin (HTTP 8080, no caching,
  forward Authorization header). viewer_protocol_policy redirect-to-https.
- GitHub OIDC provider + deploy role (trust restricted to this repo) for capstone-deploy.yml.
- variables.tf with descriptions and safe defaults, outputs.tf (cloudfront_domain, ecr_repo_url, instance_id, bucket name, role arn).
- README with cost warning, init/plan/apply/destroy steps, and how to run the deploy workflow.
Then write .github/workflows/capstone-deploy.yml (workflow_dispatch only, OIDC, push to ECR, s3 sync, CloudFront
invalidation, `aws ssm send-command` to restart the container).
Verify: `terraform fmt -check -recursive` and `terraform init -backend=false && terraform validate`.
```

## What to check in the output
- [ ] `terraform validate` passes, and `terraform plan` (if you have a sandbox account) shows only the resources you expect.
- [ ] RDS has `publicly_accessible = false`. It is not reachable from the internet, and only the backend's security group can reach port 5432.
- [ ] The S3 bucket is **not** public. A bucket policy allows `s3:GetObject` only to the CloudFront distribution (OAC).
- [ ] No security group allows port 22 or 5432 from `0.0.0.0/0`.
- [ ] Secrets are in SSM SecureString and never in `user_data` in plaintext, `terraform.tfvars` or Git. Note that `tfstate` holds the generated password, so keep state private.
- [ ] The deploy workflow uses `role-to-assume` (OIDC), with no `AWS_ACCESS_KEY_ID`.
- [ ] Run the `security-reviewer` agent on `infra/` and the deploy workflow, and fix every High or Critical finding.
- [ ] **Run `terraform destroy` when you finish.**

```bash
git add infra ../.github && git commit -m "Phase 8: AWS IaC + deploy workflow" && git tag phase-8-aws
```
