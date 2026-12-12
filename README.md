# Portico Digital Client Provisioner

![Status](https://img.shields.io/badge/status-active-1f883d) ![Platform](https://img.shields.io/badge/platform-white--label%20real%20estate-0969da) ![Java](https://img.shields.io/badge/Java-JBoss%20EAP-b07219) ![License](https://img.shields.io/badge/license-proprietary-6f42c1)

The **Portico Digital Client Provisioner** is the provisioning and configuration foundation for deploying consistent, white-label real estate web experiences from a shared application platform.

Built by **Portico Digital LLC**, the provisioner is designed to reduce one-off client implementation work while preserving the configuration, branding, infrastructure integration, and operational controls required for each client deployment.

## Table of Contents

- [Purpose](#purpose)
- [Provisioning Model](#provisioning-model)
  - [New client provisioning](#new-client-provisioning)
  - [Existing client updates](#existing-client-updates)
- [Core Areas](#core-areas)
- [Repository Structure](#repository-structure)
- [Build](#build)
- [Configuration and Secrets](#configuration-and-secrets)
- [Change Control](#change-control)
- [Repository Hygiene](#repository-hygiene)
- [Security](#security)
- [Product Direction](#product-direction)
- [Ownership](#ownership)
- [Proprietary Notice](#proprietary-notice)

## Purpose

The Client Provisioner provides a controlled path for turning shared application capabilities and client-specific configuration into deployable client environments.

The project is intended to help Portico Digital:

- create new client deployments from a consistent foundation;
- apply client-specific branding and configuration;
- generate application properties and deployment artifacts;
- integrate application, datasource, media-storage, and email configuration;
- update existing client deployments without treating every change as a new installation; and
- preserve a repeatable, reviewable provisioning process as the platform evolves.

## Provisioning Model

At a high level, the provisioning flow is:

**Client configuration → Client Provisioner → Generated client application → Runtime environment**

The provisioner separates shared platform behavior from client-specific values so that improvements can be made centrally while individual deployments retain their required identity and configuration.

Two operating paths are important:

### New client provisioning

A new client starts from the shared application foundation and receives the configuration required for that deployment, including supported branding, application properties, infrastructure integration, and enabled features.

### Existing client updates

Existing deployments can be updated through a controlled path intended to preserve client-specific settings while applying supported changes from the shared platform.

## Core Areas

The provisioner source currently covers the following areas:

- authentication and access filtering;
- feature and catalog definitions;
- default configuration;
- palette and presentation configuration;
- client property generation;
- provisioning workflow and validation;
- generated provisioning scripts;
- archive/package handling; and
- the provisioner web interface.

As the platform expands, additional provisioning capabilities should remain consistent with this shared-foundation model rather than introducing client-specific forks into the core application.

## Repository Structure

```text
.
├── build.sh
├── resources/
│   └── defaults.properties
├── src/com/lux/provisioner/
│   ├── AuthFilter.java
│   ├── Catalog.java
│   ├── Checker.java
│   ├── Defaults.java
│   ├── Feature.java
│   ├── LoginServlet.java
│   ├── Palette.java
│   ├── PosixZip.java
│   ├── PropertiesBuilder.java
│   ├── ProvisionServlet.java
│   ├── ScriptBuilder.java
│   └── Ui.java
└── web/
    ├── WEB-INF/web.xml
    └── index.jsp
```

Generated build output, deployment artifacts, temporary working trees, historical backup files, compiled classes, and local operational files are intentionally excluded from source control.

## Build

The repository includes `build.sh` as the canonical project build entry point.

Build products are not committed to the repository. A build should be produced from reviewed source and validated separately before installation or deployment.

## Configuration and Secrets

Client configuration belongs in the appropriate provisioning inputs and runtime configuration mechanisms. Credentials and secrets must not be committed to this repository.

Examples include:

- database passwords;
- application and administrative passwords;
- SMTP credentials;
- API credentials and access tokens;
- GitHub personal access tokens;
- private keys; and
- environment-specific secrets.

Operational secrets should be supplied through the approved external secret or runtime configuration mechanism for the target environment.

## Change Control

The Client Provisioner is maintained as an independent Git repository so that provisioning changes can be reviewed and versioned separately from generated client applications and unrelated platform work.

The general change-control principle is:

1. inspect the current authority and define a narrow change;
2. prepare and review the candidate change;
3. validate the build and resulting artifacts;
4. install or deploy only after validation succeeds;
5. perform runtime acceptance where applicable; and
6. commit and tag the accepted authority.

Accepted baselines may be represented by annotated Git tags. The initial repository baseline was established with the tag:

`provisioner-video-mount-artifact-gap`

## Repository Hygiene

Source control is intended to contain the canonical source required to understand, build, and maintain the provisioner.

The repository intentionally excludes items such as:

- generated build directories;
- WAR and compiled class files;
- temporary working material;
- local deployment markers;
- historical `*.bak*` and `*.before-*` copies; and
- other machine-local or generated artifacts.

Historical operational evidence may be retained outside the repository where appropriate without becoming part of the product source tree.

## Security

Changes to provisioning code should be treated as security-sensitive because provisioning can influence generated client configuration and runtime behavior.

Contributors and maintainers should:

- keep credentials and tokens out of source control;
- review generated configuration before deployment;
- preserve environment boundaries;
- avoid embedding host-specific secrets or credentials in source;
- keep production changes separate from development validation; and
- use least-privilege credentials for external services and repository access.

## Product Direction

The Client Provisioner is part of Portico Digital's broader white-label real estate platform strategy. Its role is to make client delivery increasingly repeatable without sacrificing the professional presentation and client-specific configuration expected from a production service.

Provisioning features should therefore favor:

- reusable platform capabilities over one-off client code;
- explicit configuration over hidden assumptions;
- safe updates as well as initial creation;
- operational validation before promotion; and
- maintainable client deployments that can continue to receive platform improvements.

## Ownership

**Portico Digital LLC**

This repository contains the Client Provisioner platform source maintained for Portico Digital's client-deployment workflow.

## Proprietary Notice

Copyright © Portico Digital LLC. All rights reserved.

This repository and its contents are proprietary and confidential unless Portico Digital LLC expressly designates specific material otherwise. No license to copy, distribute, sublicense, publish, or create derivative works is granted by the presence of this source code in a Git repository.
