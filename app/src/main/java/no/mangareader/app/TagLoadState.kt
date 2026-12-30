package no.mangareader.app

/** Empty is a finished request, never the initial/intermediate state. */
internal fun tagRegisterPending(visible:Boolean,inputReady:Boolean,loading:Boolean,completedCurrent:Boolean,failedCurrent:Boolean):Boolean =
    visible&&!failedCurrent&&(!inputReady||loading||!completedCurrent)
