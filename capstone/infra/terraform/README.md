# AWS infrastructure (Terraform)

> Book: Ch 1, Step 6 "DevOps and Deployment (AWS)": *backend on EC2, PostgreSQL on RDS, frontend on S3 + CloudFront, environment variables management, CI/CD using GitHub Actions.* Architecture: [`../../docs/architecture.md`](../../docs/architecture.md#aws-deployment-topology).

> ## ⚠️ Cost warning
> **`terraform apply` creates billable AWS resources.** These include an RDS instance (db.t4g.micro), an EC2 instance (t3.small), an Elastic IP and public IPv4 address, a CloudFront distribution, S3, ECR and SSM.
> A rough cost is **US $25–40 per month** if you leave it running, though prices vary by region and change over time. The free tier may cover part of it.
> - Use a **sandbox account** and set an **AWS Budgets alarm** before you apply.
> - Run **`terraform destroy`** as soon as you finish experimenting.
> - Nothing in this repository runs `apply` automatically. CI only validates.

## What it creates
| File | Resources |
|---|---|
| `network.tf` | A VPC (`10.0.0.0/16`), 2 public and 2 private subnets across 2 AZs, an IGW and a public route table. A backend security group allows **8080 only from CloudFront's origin-facing prefix list**. A DB security group allows **5432 only from the backend security group**. No SSH. |
| `database.tf` | RDS PostgreSQL 16 in the **private** subnets: `publicly_accessible = false`, encrypted, with a generated password. |
| `ssm.tf` | SSM Parameter Store `/taskmanager/<env>/…`: `SPRING_DATASOURCE_*`, `APP_JWT_SECRET` (a generated 384-bit key, SecureString), `APP_JWT_EXPIRATION_MINUTES`, `APP_CORS_ALLOWED_ORIGINS`, plus the deployed image tag. |
| `compute.tf` | ECR (immutable tags, scan on push), an EC2 instance (Amazon Linux 2023, **IMDSv2 required**, encrypted disk) with an instance role (SSM Session Manager, ECR pull, read its own parameters), and an Elastic IP. **`user_data`** installs Docker and `/opt/taskmanager/run-backend.sh`, which reads SSM and runs the backend container on 8080. |
| `frontend.tf` | A private S3 bucket (block public access, versioning, SSE) and a **CloudFront distribution with OAC**. The default behavior serves the SPA from S3, with a CloudFront Function that falls back to `/index.html`. `/api/*` goes to the EC2 origin with caching disabled and all viewer headers forwarded, including `Authorization`. AWS-managed security headers are added. |
| `github_oidc.tf` | Optional: a GitHub OIDC provider and a least-privilege deploy role for [`capstone-deploy.yml`](../../../.github/workflows/capstone-deploy.yml). |
| `variables.tf`, `outputs.tf` | Inputs with safe defaults, and the outputs you need for the deploy workflow. |

```
Browser ──HTTPS──► CloudFront ──(OAC)──► S3 (SPA)
                       └── /api/* ──HTTP:8080──► EC2 (Docker: backend) ──5432──► RDS (private subnets)
                                                    └── reads config from SSM Parameter Store
```

## Prerequisites
- Terraform 1.6 or later (or Docker: `alias terraform='docker run --rm -it -v "$PWD:/src" -w /src -v ~/.aws:/root/.aws hashicorp/terraform:1.9'`)
- AWS credentials for a **sandbox** account (`aws sts get-caller-identity` should work)

## Steps
```bash
cd capstone/infra/terraform
cp terraform.tfvars.example terraform.tfvars    # set region, env, and (optionally) github_repository

terraform init                  # downloads the providers
terraform fmt -check            # style
terraform validate              # static checks
terraform plan -out tfplan      # READ THE PLAN: what will be created, and what will it cost?
terraform apply tfplan          # creates the resources (this costs money)
terraform output                # app_url, ids, and values for the GitHub variables

# ... deploy with the GitHub workflow (below), test the app at app_url ...

terraform destroy               # removes everything. Don't forget this step.
```

The first `apply` takes about 10–15 minutes (RDS and CloudFront are slow to create). Until the first deploy, the EC2 host has no image to run, so `/api/*` returns 502. That is expected.

## Deploying the app (optional)
1. Set `github_repository = "<you>/tpsd-companion"` and apply. This creates the OIDC role.
2. In GitHub, go to **Settings → Secrets and variables → Actions → Variables** and add the values from `terraform output`:
   `AWS_REGION`, `AWS_DEPLOY_ROLE_ARN`, `ECR_REPOSITORY`, `SPA_BUCKET`, `CLOUDFRONT_DISTRIBUTION_ID`, `EC2_INSTANCE_ID` and `IMAGE_TAG_PARAMETER`.
3. Create a GitHub **environment** named `production` (optionally with required reviewers).
4. Go to **Actions → capstone-deploy → Run workflow**.

## Operating it
- Shell access without SSH: `aws ssm start-session --target $(terraform output -raw backend_instance_id)`
- Container logs: `sudo docker logs -f taskmanager-backend`
- Rotate the JWT secret: `terraform apply -replace=random_bytes.jwt_secret`, then rerun the deploy workflow, or run `/opt/taskmanager/run-backend.sh` on the host. Every user has to log in again.

## Security notes and known trade-offs (for learning)
- **Terraform state contains secrets** (the DB password and JWT key). Keep the state private. Use an encrypted S3 backend for a team.
- **CloudFront → EC2 is plain HTTP** on 8080, restricted to CloudFront IP ranges. For end-to-end TLS, put an ALB with an ACM certificate in front of EC2, or use an HTTPS origin.
- **There is a single EC2 instance and a single-AZ RDS instance.** This setup has no high availability. The production path is an ALB, an Auto Scaling Group (or ECS/Fargate) and Multi-AZ RDS. See the ADRs.
- There is no NAT gateway, to save about $32 per month. EC2 sits in a public subnet with a tight security group. RDS has no internet route at all.

## Validate without AWS credentials
```bash
docker run --rm -v "$PWD:/src" -w /src hashicorp/terraform:1.9 fmt -check -recursive
docker run --rm -e TF_DATA_DIR=/tmp/tf -v "$PWD:/src" -w /src --entrypoint sh hashicorp/terraform:1.9 \
  -c 'terraform init -backend=false -input=false && terraform validate'
```
