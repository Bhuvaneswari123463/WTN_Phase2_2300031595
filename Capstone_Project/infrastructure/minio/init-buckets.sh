#!/bin/sh
set -eu

# Initialize private MinIO buckets idempotently for LearnSphere services.

mc alias set learnsphere http://minio:9000 "${MINIO_ROOT_USER}" "${MINIO_ROOT_PASSWORD}"

for bucket in \
  "${MINIO_MATERIALS_BUCKET}" \
  "${MINIO_ASSESSMENTS_BUCKET}" \
  "${MINIO_CERTIFICATES_BUCKET}"
do
  echo "Ensuring private bucket '${bucket}' exists..."
  mc mb --ignore-existing "learnsphere/${bucket}"
  mc anonymous set none "learnsphere/${bucket}"
done

echo "LearnSphere MinIO buckets initialized successfully."
