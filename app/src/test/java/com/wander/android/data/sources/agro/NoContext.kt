package com.wander.android.data.sources.agro

import android.content.ContextWrapper

/** For what only wants a context to name the device, in tests that have already named it. */
internal object NoContext : ContextWrapper(null)
