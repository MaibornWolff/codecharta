import { FULL_INVALIDATION, propagate } from "./renderInvalidation"

describe("renderInvalidation", () => {
    describe("propagate", () => {
        it("should make labels and arrows stale when the geometry is stale", () => {
            // Arrange
            const partial = { geometry: true }

            // Act
            const invalidation = propagate(partial)

            // Assert
            expect(invalidation).toEqual(FULL_INVALIDATION)
        })

        it("should make labels stale when the colors are stale", () => {
            // Arrange
            const partial = { colors: true }

            // Act
            const invalidation = propagate(partial)

            // Assert
            expect(invalidation.labels).toBe(true)
        })

        it("should not make arrows stale when only the colors are stale", () => {
            // Arrange
            const partial = { colors: true }

            // Act
            const invalidation = propagate(partial)

            // Assert
            expect(invalidation.arrows).toBe(false)
        })
    })
})
