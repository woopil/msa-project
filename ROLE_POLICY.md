# Role Policy

## Purpose

This document defines the role contract used across `api-gateway`, `member-service`, `board-service`, and `vue-frontend`.

Roles are carried in JWT claims and forwarded by `api-gateway` to backend services through the `X-User-Role` header.

## Roles

| Role | Label | Description |
|---|---|---|
| `ADMIN` | 관리자 | System administrator with full management privileges. |
| `MANAGER` | 담당자 | Operator role for content and popup management. |
| `USER` | 사용자 | Regular authenticated user. |

## Current Implementation

| Feature | ADMIN | MANAGER | USER | Notes |
|---|---:|---:|---:|---|
| Board list/detail view | Yes | Yes | Yes | Public through authenticated or public board APIs depending on route. |
| Board create | Yes | Yes | Yes | Requires `X-User-Id`. |
| Own board update | Yes | Yes | Yes | Only the original writer can update. |
| Own board delete | Yes | Yes | Yes | Original writer can delete. |
| Other user's board delete | Yes | No | No | `board-service` currently allows only `ADMIN`. |
| Active popup view | Yes | Yes | Yes | Public active popup endpoint. |
| Popup management | Yes | Yes | No | `ADMIN` and `MANAGER` can create, update, delete, and list managed popups. |
| Member management list | Yes | Yes | No | `ADMIN` and `MANAGER` can view managed members. |
| Member role update | Yes | No | No | Only `ADMIN`; self role update is blocked. |
| Member suspend/release | Yes | Yes | No | `ADMIN` and `MANAGER`; self suspension is blocked. |
| Member delete/restore | Yes | No | No | Only `ADMIN`; self deletion is blocked. |
| Member status history view | Yes | Yes | No | `ADMIN` and `MANAGER` can view status histories. |

## Recommended Policy

The recommended long-term policy is:

| Feature | ADMIN | MANAGER | USER |
|---|---:|---:|---:|
| Board list/detail view | Yes | Yes | Yes |
| Board create | Yes | Yes | Yes |
| Own board update/delete | Yes | Yes | Yes |
| Other user's board delete | Yes | Yes | No |
| Popup management | Yes | Yes | No |
| Member management list | Yes | Yes | No |
| Member status history view | Yes | Yes | No |
| Member suspend/release | Yes | Yes | No |
| Member role update | Yes | No | No |
| Member delete/restore | Yes | No | No |

## Rules

- `ADMIN` can perform all management actions.
- `MANAGER` can manage operational content and user status, but cannot change roles or delete/restore members.
- `USER` can use normal board features and manage only their own content.
- A user must not change their own role.
- A user must not suspend or delete their own account through management APIs.
- Services must treat unknown or missing roles as `USER`.

## Service Contract

- `member-service` defines roles in `Role`.
- `board-service` defines matching role values in `RoleType`.
- `vue-frontend` defines matching role values in `roleUtils.js`.
- Any new role must be added to all three places and documented here.

## Security Boundary

Backend services currently trust `X-User-Id`, `X-Login-Id`, and `X-User-Role` headers forwarded by `api-gateway`.

In production, direct access to internal services must be blocked so clients cannot forge these headers.
