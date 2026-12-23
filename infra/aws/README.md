# AWS deployment (optional)

**Never applied.** The project's AWS budget is 0 EUR. This configuration is validated and tested against a
mocked provider only, so expect to fix details on a first real run. The working deployment is the root
`Dockerfile`, which runs on any container host.

```
Internet ─► ALB (HTTPS) ─► ECS Fargate, 1 task ─► RDS PostgreSQL (private subnets)
                              └─ Secrets Manager, CloudWatch Logs
```

## Cost

The load balancer, the Fargate task, the database, public IPv4 addresses and secrets are all billed while they
exist, whether or not anyone uses the site. Expect tens of euros a month; check the
[AWS calculator](https://calculator.aws) first. As a safeguard, every plan fails until `accept_costs = true`.

## Check it without an account

```bash
terraform init -backend=false && terraform validate && terraform test
```

## Deploy

1. Create an ACM certificate for the domain, and a remote state bucket if more than one person will deploy.
2. Write `terraform.tfvars` with `accept_costs`, `domain`, `certificate_arn`, `image_tag`.
3. Create the registry and the secret first: `terraform apply -target=aws_ecr_repository.app -target=aws_secretsmanager_secret.jwt`
4. Push the image under `image_tag`, and set the secret with `aws secretsmanager put-secret-value`.
5. `terraform apply`, then point the domain's CNAME to the `load_balancer` output.

Email and SMS are off until the provider variables from [.env.example](../../.env.example) are added to the task;
put passwords in Secrets Manager.

## Remove

Deletion protection must be switched off first (`deletion_protection = false`, apply), then `terraform destroy`.
A final database snapshot is kept, and is billed until deleted.
