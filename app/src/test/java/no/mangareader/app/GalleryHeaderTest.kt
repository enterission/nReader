package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test

class GalleryHeaderTest {
    @Test fun onlyGallerySectionsHaveLayoutControl() {
        assertTrue(libraryHeaderShowsGallery(LibrarySection.FAVORITES,false))
        assertTrue(libraryHeaderShowsGallery(LibrarySection.DOWNLOADS,false))
        assertFalse(libraryHeaderShowsGallery(LibrarySection.BOOKMARKS,false))
        assertFalse(libraryHeaderShowsGallery(LibrarySection.COLLECTIONS,false))
        assertTrue(libraryHeaderShowsGallery(LibrarySection.COLLECTIONS,true))
    }

    @Test fun sharedHeaderIsScopedToCatalogueAndLibraryDestinations() {
        for (destination in listOf(Destination.HOME,Destination.LATEST,Destination.HISTORY)) {
            assertTrue(boxedCatalogueHeader(destination))
            assertTrue(catalogueHeaderShowsGallery(destination,false))
        }
        assertTrue(boxedCatalogueHeader(Destination.FAVORITES))
        assertFalse(catalogueHeaderShowsGallery(Destination.FAVORITES,false))
        assertTrue(catalogueHeaderShowsGallery(Destination.FAVORITES,true))
        for (destination in listOf(Destination.SEARCH,Destination.TAGS)) {
            assertFalse(boxedCatalogueHeader(destination))
            assertFalse(catalogueHeaderShowsGallery(destination,true))
        }
    }
}
