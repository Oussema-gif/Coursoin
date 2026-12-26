#!/usr/bin/env bash
set -euo pipefail
export DEBIAN_FRONTEND=noninteractive
apt-get update
apt-get install -y docker.io docker-compose-v2 git jq openssl
systemctl enable --now docker
snap list amazon-ssm-agent >/dev/null || snap install amazon-ssm-agent --classic
snap start --enable amazon-ssm-agent
install -d -m 0700 /opt/coursoin
