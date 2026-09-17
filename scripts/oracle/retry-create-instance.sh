#!/usr/bin/env bash
set -euo pipefail
trap 'status=$?; echo "Provisioning failed at line $LINENO (exit $status)." >&2' ERR

: "${OCI_COMPARTMENT_ID:?OCI_COMPARTMENT_ID is required}"
: "${OCI_TENANCY_ID:?OCI_TENANCY_ID is required}"
: "${INSTANCE_SSH_PUBLIC_KEY:?INSTANCE_SSH_PUBLIC_KEY is required}"

instance_name="bay-parfume"
vcn_name="bay-parfume-vcn"
subnet_name="bay-parfume-public-subnet"
nsg_name="bay-parfume-public-nsg"

existing_instance_id="$({
  oci compute instance list \
    --compartment-id "$OCI_COMPARTMENT_ID" \
    --display-name "$instance_name" \
    --all \
    --query "data[?\"lifecycle-state\"!='TERMINATED'].id | [0]" \
    --raw-output
} 2>/dev/null || true)"
echo "Checked for an existing instance."

if [[ -n "$existing_instance_id" && "$existing_instance_id" != "null" ]]; then
  echo "Instance already exists: $existing_instance_id"
  exit 0
fi

vcn_id="$(oci network vcn list \
  --compartment-id "$OCI_COMPARTMENT_ID" \
  --display-name "$vcn_name" \
  --all \
  --query "data[?\"lifecycle-state\"=='AVAILABLE'].id | [0]" \
  --raw-output)"

if [[ -z "$vcn_id" || "$vcn_id" == "null" ]]; then
  vcn_json="$(oci network vcn create \
    --compartment-id "$OCI_COMPARTMENT_ID" \
    --display-name "$vcn_name" \
    --cidr-block 10.42.0.0/16 \
    --dns-label bayparfume \
    --wait-for-state AVAILABLE)"
  vcn_id="$(jq -r '.data.id' <<<"$vcn_json")"
fi
echo "VCN is ready."

route_table_id="$(oci network vcn get \
  --vcn-id "$vcn_id" \
  --query 'data."default-route-table-id"' \
  --raw-output)"

igw_id="$(oci network internet-gateway list \
  --compartment-id "$OCI_COMPARTMENT_ID" \
  --vcn-id "$vcn_id" \
  --display-name bay-parfume-internet-gateway \
  --all \
  --query "data[?\"lifecycle-state\"=='AVAILABLE'].id | [0]" \
  --raw-output)"

if [[ -z "$igw_id" || "$igw_id" == "null" ]]; then
  igw_id="$(oci network internet-gateway create \
    --compartment-id "$OCI_COMPARTMENT_ID" \
    --vcn-id "$vcn_id" \
    --display-name bay-parfume-internet-gateway \
    --is-enabled true \
    --wait-for-state AVAILABLE \
    --query data.id \
    --raw-output)"
fi
echo "Internet gateway is ready."

route_rules="$(jq -cn --arg igw "$igw_id" '[{destination:"0.0.0.0/0",destinationType:"CIDR_BLOCK",networkEntityId:$igw}]')"
oci network route-table update \
  --rt-id "$route_table_id" \
  --route-rules "$route_rules" \
  --force >/dev/null
echo "Public route is ready."

subnet_id="$(oci network subnet list \
  --compartment-id "$OCI_COMPARTMENT_ID" \
  --vcn-id "$vcn_id" \
  --display-name "$subnet_name" \
  --all \
  --query "data[?\"lifecycle-state\"=='AVAILABLE'].id | [0]" \
  --raw-output)"

if [[ -z "$subnet_id" || "$subnet_id" == "null" ]]; then
  subnet_id="$(oci network subnet create \
    --compartment-id "$OCI_COMPARTMENT_ID" \
    --vcn-id "$vcn_id" \
    --display-name "$subnet_name" \
    --cidr-block 10.42.1.0/24 \
    --dns-label public \
    --route-table-id "$route_table_id" \
    --prohibit-public-ip-on-vnic false \
    --wait-for-state AVAILABLE \
    --query data.id \
    --raw-output)"
fi
echo "Subnet is ready."

nsg_id="$(oci network nsg list \
  --compartment-id "$OCI_COMPARTMENT_ID" \
  --vcn-id "$vcn_id" \
  --display-name "$nsg_name" \
  --all \
  --query "data[?\"lifecycle-state\"=='AVAILABLE'].id | [0]" \
  --raw-output)"

if [[ -z "$nsg_id" || "$nsg_id" == "null" ]]; then
  nsg_id="$(oci network nsg create \
    --compartment-id "$OCI_COMPARTMENT_ID" \
    --vcn-id "$vcn_id" \
    --display-name "$nsg_name" \
    --wait-for-state AVAILABLE \
    --query data.id \
    --raw-output)"

  ingress_rules='[
    {"direction":"INGRESS","protocol":"6","source":"0.0.0.0/0","sourceType":"CIDR_BLOCK","tcpOptions":{"destinationPortRange":{"min":22,"max":22}}},
    {"direction":"INGRESS","protocol":"6","source":"0.0.0.0/0","sourceType":"CIDR_BLOCK","tcpOptions":{"destinationPortRange":{"min":80,"max":80}}},
    {"direction":"INGRESS","protocol":"6","source":"0.0.0.0/0","sourceType":"CIDR_BLOCK","tcpOptions":{"destinationPortRange":{"min":443,"max":443}}}
  ]'
  oci network nsg rules add \
    --network-security-group-id "$nsg_id" \
    --security-rules "$ingress_rules" >/dev/null
fi
echo "Network security group is ready."

image_id="$(oci compute image list \
  --compartment-id "$OCI_TENANCY_ID" \
  --operating-system 'Canonical Ubuntu' \
  --shape VM.Standard.A1.Flex \
  --sort-by TIMECREATED \
  --sort-order DESC \
  --all \
  --query "data[?contains(\"display-name\", '24.04') && contains(\"display-name\", 'aarch64')].id | [0]" \
  --raw-output)"
echo "Checked for a compatible boot image."

if [[ -z "$image_id" || "$image_id" == "null" ]]; then
  echo "No compatible Ubuntu 24.04 aarch64 image found." >&2
  exit 1
fi

mapfile -t availability_domains < <(oci iam availability-domain list \
  --compartment-id "$OCI_TENANCY_ID" \
  --query 'data[].name' \
  --raw-output | jq -r '.[]')
echo "Loaded ${#availability_domains[@]} availability domains."

ssh_key_file="$(mktemp)"
trap 'rm -f "$ssh_key_file"' EXIT
printf '%s\n' "$INSTANCE_SSH_PUBLIC_KEY" > "$ssh_key_file"

for availability_domain in "${availability_domains[@]}"; do
  echo "Trying $availability_domain..."
  set +e
  launch_output="$(oci compute instance launch \
    --availability-domain "$availability_domain" \
    --compartment-id "$OCI_COMPARTMENT_ID" \
    --display-name "$instance_name" \
    --shape VM.Standard.A1.Flex \
    --shape-config '{"ocpus":1,"memoryInGBs":6}' \
    --image-id "$image_id" \
    --subnet-id "$subnet_id" \
    --nsg-ids "[\"$nsg_id\"]" \
    --assign-public-ip true \
    --ssh-authorized-keys-file "$ssh_key_file" \
    --wait-for-state RUNNING \
    --max-wait-seconds 600 2>&1)"
  launch_status=$?
  set -e

  if (( launch_status == 0 )); then
    instance_id="$(jq -r '.data.id' <<<"$launch_output")"
    echo "Created instance: $instance_id"
    {
      echo "## Oracle Always Free VM created"
      echo
      echo "Instance ID: \`$instance_id\`"
      echo "Availability domain: \`$availability_domain\`"
    } >> "$GITHUB_STEP_SUMMARY"
    exit 0
  fi

  if grep -Eqi 'Out of (host )?capacity' <<<"$launch_output"; then
    echo "No capacity in $availability_domain."
    continue
  fi

  printf '%s\n' "$launch_output" >&2
  exit "$launch_status"
done

echo "No Ampere A1 capacity is available in this run. GitHub Actions will retry on schedule."
