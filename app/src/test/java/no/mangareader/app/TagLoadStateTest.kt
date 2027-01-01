package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class TagLoadStateTest {
    @Test fun initialAndDebouncedRequestArePending(){
        assertTrue(tagRegisterPending(true,false,false,false,false))
        assertTrue(tagRegisterPending(true,true,false,false,false))
        assertTrue(tagRegisterPending(true,true,true,false,false))
    }
    @Test fun finishedEmptyAndFailureAreNotLoading(){
        assertFalse(tagRegisterPending(true,true,false,true,false))
        assertFalse(tagRegisterPending(true,true,false,false,true))
    }
    @Test fun closedRegisterNeverAnimates(){
        assertFalse(tagRegisterPending(false,false,true,false,false))
    }
    @Test fun aStaleResponseDoesNotResolveCurrentRequest(){
        assertTrue(tagRegisterPending(true,true,false,false,false))
    }
    @Test fun initialSkeletonOnlyForPendingMissingContent(){
        assertTrue(showInitialSkeleton(true,false,false))
        assertFalse(showInitialSkeleton(true,true,false))
        assertFalse(showInitialSkeleton(true,false,true))
        assertFalse(showInitialSkeleton(false,false,false))
        assertFalse(showInitialSkeleton(false,true,false))
    }
}
