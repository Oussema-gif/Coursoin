data "aws_subnet" "public" {
  id = var.public_subnet_id
}

data "aws_ami" "ubuntu" {
  owners      = ["099720109477"]
  most_recent = true
  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }
}

resource "aws_security_group" "web" {
  name_prefix = "coursoin-"
  vpc_id      = data.aws_subnet.public.vpc_id
  ingress {
    from_port   = 443
    to_port     = 443
    protocol    = "tcp"
    cidr_blocks = [var.web_cidr]
  }
  dynamic "egress" {
    for_each = toset(["80", "443"])
    content {
      from_port   = tonumber(egress.value)
      to_port     = tonumber(egress.value)
      protocol    = "tcp"
      cidr_blocks = ["0.0.0.0/0"]
    }
  }
}

resource "aws_iam_role" "host" {
  name_prefix = "coursoin-"
  assume_role_policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Action = "sts:AssumeRole", Effect = "Allow", Principal = { Service = "ec2.amazonaws.com" } }]
  })
}

resource "aws_iam_role_policy_attachment" "ssm" {
  role       = aws_iam_role.host.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_instance_profile" "host" {
  name_prefix = "coursoin-"
  role        = aws_iam_role.host.name
}

resource "aws_instance" "host" {
  ami                         = data.aws_ami.ubuntu.id
  instance_type               = var.instance_type
  subnet_id                   = var.public_subnet_id
  associate_public_ip_address = true
  vpc_security_group_ids      = [aws_security_group.web.id]
  iam_instance_profile        = aws_iam_instance_profile.host.name
  depends_on                  = [aws_iam_role_policy_attachment.ssm]
  user_data                   = file("${path.module}/../scripts/bootstrap.sh")
  metadata_options {
    http_tokens                 = "required"
    http_put_response_hop_limit = 1
  }
  root_block_device {
    volume_size = var.volume_gib
    volume_type = "gp3"
    encrypted   = true
  }
  tags = { Name = "Coursoin", Domain = var.domain }
  lifecycle {
    ignore_changes = [ami]
  }
}

resource "aws_s3_bucket" "backup" {
  count         = var.enable_backups ? 1 : 0
  bucket_prefix = "coursoin-backup-"
  force_destroy = false
}
resource "aws_s3_bucket_public_access_block" "backup" {
  count                   = var.enable_backups ? 1 : 0
  bucket                  = aws_s3_bucket.backup[0].id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}
resource "aws_s3_bucket_server_side_encryption_configuration" "backup" {
  count  = var.enable_backups ? 1 : 0
  bucket = aws_s3_bucket.backup[0].id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}
resource "aws_s3_bucket_versioning" "backup" {
  count  = var.enable_backups ? 1 : 0
  bucket = aws_s3_bucket.backup[0].id
  versioning_configuration {
    status = "Enabled"
  }
}
resource "aws_iam_role_policy" "upload" {
  count = var.enable_backups ? 1 : 0
  role  = aws_iam_role.host.id
  policy = jsonencode({
    Version   = "2012-10-17"
    Statement = [{ Effect = "Allow", Action = "s3:PutObject", Resource = "${aws_s3_bucket.backup[0].arn}/mysql/*" }]
  })
}
