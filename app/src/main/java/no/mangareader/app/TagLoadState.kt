package no.mangareader.app

/** Empty is a finished request, never the initial/intermediate state. */
internal fun tagRegisterPending(visible:Boolean,inputReady:Boolean,loading:Boolean,completedCurrent:Boolean,failedCurrent:Boolean):Boolean =
    visible&&!failedCurrent&&(!inputReady||loading||!completedCurrent)

/** A successful empty result is content too. Never animate over a result or terminal error. */
internal fun showInitialSkeleton(pending:Boolean,hasContent:Boolean,failed:Boolean):Boolean =
    pending&&!hasContent&&!failed
