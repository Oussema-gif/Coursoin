# Single-host AWS deployment

This is an operator runbook for a future synthetic demonstration. Terraform was validated locally. No AWS resources or public endpoint were created.

## Budget and prerequisites

Use a sandbox account with MFA, short-lived CLI credentials and a billing alert. Estimate costs in the [AWS calculator](https://calculator.aws/) for the chosen region before requesting approval. Include run hours × instance rate, public IPv4 hours, 32 GiB gp3, snapshots, internet egress, optional S3 versions and requests, DNS, domain, certificate and log ingestion. Stopping EC2 leaves storage charges. Budget alerts do not stop spending. Avoid assuming any allowance.

Install [Terraform](https://developer.hashicorp.com/terraform/install) 1.11.4, [AWS CLI v2](https://docs.aws.amazon.com/cli/latest/userguide/getting-started-install.html) and the [Session Manager plugin](https://docs.aws.amazon.com/systems-manager/latest/userguide/session-manager-working-with-install-plugin.html). The provisioning identity needs permission for EC2, security groups, passing and creating the instance role and optional S3 configuration. Use a public subnet in the selected region with DNS, an internet gateway route and outbound access to package repositories and AWS endpoints. No NAT, public SSH, load balancer or cluster is created.

## Prepare and review

```bash
cd infrastructure/terraform
cp terraform.tfvars.example terraform.tfvars
# Replace subnet, region, hostname and reviewer IPv4 CIDR.
terraform init -backend=false
terraform fmt -check
terraform validate
```

These checks need provider downloads. They do not check account permissions, quotas, subnet routes, availability or cost. Keep state encrypted and backed up outside Git. For shared infrastructure configure a protected remote backend before provisioning. The following steps require separate approval and an authorized operator.

1. Run `aws sts get-caller-identity` and check the account. Run `terraform plan -out=review.tfplan`. Inspect every action. Only an authorized operator should apply that reviewed plan. Do not commit plan files.
2. Read `terraform output dns_a_record` and create an A record for the domain. The public IP can change on stop/start. The default machine is x86-64 Ubuntu 24.04 on t3.medium. EC2 user data installs Docker and Compose. The encrypted root disk holds Docker volumes. Replacement or termination may destroy that disk.
3. Connect using `aws ssm start-session --region REGION --target INSTANCE_ID`. See [SSM permissions](https://docs.aws.amazon.com/systems-manager/latest/userguide/setup-instance-permissions.html) and [Ubuntu agent instructions](https://docs.aws.amazon.com/systems-manager/latest/userguide/agent-install-ubuntu-64-snap.html). Check `sudo cloud-init status --wait`, Docker and Compose 2.24.4 or later. The instance role has the AWS managed SSM core policy plus optional upload permission. Restrict operator access to Session Manager.
4. Use a reviewed Git checkout or transfer a reviewed archive into /opt/coursoin using an approved mechanism. For a public repository, use `sudo git clone REPOSITORY_URL /opt/coursoin` and check out the reviewed commit. The infrastructure does not fetch an unreviewed branch. Use a privileged shell on the host for Docker operations.
5. Obtain a trusted certificate using a DNS challenge. Only TCP 443 from web_cidr is open. Keep the certificate and key in a dedicated directory outside Git. Give container UID 101 read access via a dedicated group or ACL. For example set directory owner root, group 101 and mode 750, and key mode 640 with the same group. Copy actual files, avoiding symlinks to paths outside the mount. Arrange renewal, replace files and reload Nginx after checking the configuration.

## Start the reviewed release

From the host checkout, run the generator once. Edit .env privately to match DOMAIN and add TLS_DIR with the absolute certificate directory. Replace generated secrets according to your rotation policy. Do not put secrets into user data or Terraform variables.

```bash
cd /opt/coursoin
test -f .env || infrastructure/scripts/init-env.sh
# Finish editing .env before the next commands.
export COMPOSE_FILE=compose.yaml:compose.production.yaml
docker compose config -q
FIRST_RUN=true docker compose up -d --build --wait
docker compose up -d --wait
docker compose ps
docker compose exec web nginx -t
```

The second startup disables bootstrap. Retrieve the initial admin password privately and retain it securely. From an allowed client request `curl -fsS https://YOUR_DOMAIN/health`, log in, and verify the dashboard with synthetic records. Never run the development seeder on this host. Check available RAM and disk before building. Keep monitoring off on constrained hosts. Build on a separate runner if the host lacks memory.

## Rollback, recovery and teardown

Back up before upgrades. Keep the previous image IDs, commit, TLS files and private environment. To roll back a schema-compatible change, check out the previous release and rebuild with the same Compose project and volume. For incompatible migrations recover a matched database into a separate project using [the recovery guide](BACKUP_RESTORE.md). Verify before redirecting DNS. Test a new host from an off-host backup after a simulated disk loss.

To retire the environment first verify an independent recovery copy. Stop Compose without volume removal. Remove DNS. Inspect `terraform plan -destroy` and have the authorized operator approve destruction separately. A nonempty versioned bucket blocks deletion. Preserve required versions or explicitly approve their removal. Check remaining snapshots, storage, DNS and billing. No automatic cleanup is scheduled.

## Optional managed migration

Provision [private RDS MySQL](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/USER_VPC.WorkingWithRDSInstanceinaVPC.html) in a subnet group spanning two availability zones. Disable public access, enforce encryption and allow 3306 only from the application security group. Configure private routing, security group egress and verified database TLS. Rehearse dump import and compare history, counts and balances. Freeze writes during cutover. Replace the Compose database dependency and URL, then validate before retiring local MySQL. Use RDS snapshots and point-in-time recovery. Add private S3 objects through scoped permissions, CloudWatch with bounded retention and a Secrets Manager retrieval step under a dedicated policy. Price these resources first. They are outside the default stack.
