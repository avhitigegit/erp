/**
 * Platform module — shared foundation used by all business modules.
 *
 * Provides: identity/auth, roles & permissions, approval engine,
 * notifications, S3 attachments, audit log, app configuration,
 * document sequences, project/site dimension.
 *
 * Other modules may only call into this module via the api sub-package.
 */
@org.springframework.modulith.ApplicationModule(
        displayName = "Platform"
)
package com.erp.platform;
