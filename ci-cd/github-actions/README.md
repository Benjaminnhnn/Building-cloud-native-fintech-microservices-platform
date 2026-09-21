# GitHub Actions

The executable workflow lives at `.github/workflows/ci-cd.yml`. Configure an
AWS IAM role for GitHub OIDC and save its ARN as the repository secret
`AWS_DEPLOY_ROLE_ARN`. Create one ECR repository for every service before the
first main-branch build.
