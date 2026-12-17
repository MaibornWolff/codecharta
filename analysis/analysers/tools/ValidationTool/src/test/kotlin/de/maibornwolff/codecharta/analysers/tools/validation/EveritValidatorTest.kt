package de.maibornwolff.codecharta.analysers.tools.validation

import com.google.gson.JsonParser
import de.maibornwolff.codecharta.model.AttributeDescriptor
import de.maibornwolff.codecharta.model.AttributeType
import de.maibornwolff.codecharta.model.ClusterMember
import de.maibornwolff.codecharta.model.DependencyLeaf
import de.maibornwolff.codecharta.model.DependencyNamespace
import de.maibornwolff.codecharta.model.DependencyNode
import de.maibornwolff.codecharta.model.Edge
import de.maibornwolff.codecharta.model.LeafEdge
import de.maibornwolff.codecharta.model.LensSet
import de.maibornwolff.codecharta.model.Node
import de.maibornwolff.codecharta.model.NodeId
import de.maibornwolff.codecharta.model.NodeType
import de.maibornwolff.codecharta.model.PluginLens
import de.maibornwolff.codecharta.model.Project
import de.maibornwolff.codecharta.serialization.LegacyFileException
import de.maibornwolff.codecharta.serialization.ProjectDeserializer
import de.maibornwolff.codecharta.serialization.ProjectSerializer
import de.maibornwolff.codecharta.util.InputHelper
import io.mockk.every
import io.mockk.mockkObject
import io.mockk.unmockkAll
import org.assertj.core.api.Assertions
import org.everit.json.schema.ValidationException
import org.everit.json.schema.loader.SchemaLoader
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import picocli.CommandLine
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.PrintStream
import kotlin.test.assertFailsWith

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class EveritValidatorTest {
    val errContent = ByteArrayOutputStream()
    val originalErr = System.err

    @AfterEach
    fun afterTest() {
        unmockkAll()
    }

    private val validator = EveritValidator(ValidationTool.SCHEMA_PATH)

    @Test
    fun `should reject a compressed legacy 1_x file with a convert hint`() {
        // Arrange: a gzipped, wrapped legacy 1.x file — check must reject it like every other command,
        // and the compressed input must still be decompressed before the legacy gate sees it.

        // Act
        val thrown =
            assertFailsWith(LegacyFileException::class) {
                validator.validate(this.javaClass.classLoader.getResourceAsStream("validCompressed.gz")!!)
            }

        // Assert
        Assertions.assertThat(thrown.message).contains("convert")
    }

    @Test
    fun `should throw exception if extracted file is invalid json`() {
        assertFailsWith(JSONException::class) {
            validator.validate(this.javaClass.classLoader.getResourceAsStream("invalidJSONCompressed.gz")!!)
        }
    }

    @Test
    fun `should reject an unwrapped compressed legacy file with a convert hint`() {
        // Act
        val thrown =
            assertFailsWith(LegacyFileException::class) {
                validator.validate(this.javaClass.classLoader.getResourceAsStream("invalidProjectCompressed.gz")!!)
            }

        // Assert
        Assertions.assertThat(thrown.message).contains("convert")
    }

    @Test
    fun `should reject a legacy 1_x file with a convert hint`() {
        // Arrange: a wrapped legacy 1.x document (checksum + data), the shape ccsh check silently accepted before.

        // Act
        val thrown =
            assertFailsWith(LegacyFileException::class) {
                validator.validate(this.javaClass.classLoader.getResourceAsStream("validFile.cc.json")!!)
            }

        // Assert
        Assertions.assertThat(thrown.message).contains("convert")
    }

    @Test
    fun `should validate a 2_0 lens-format file`() {
        val validFile = this.javaClass.classLoader
            .getResourceAsStream("validFile.cc.json")!!
            .bufferedReader()
            .readText()
        // validFile is a legacy 1.x fixture, so this exercises the convert-style legacy read.
        val project = ProjectDeserializer.deserializeProject(validFile, allowLegacy = true)
        val v2 = ProjectSerializer.serializeToString(project)

        validator.validate(ByteArrayInputStream(v2.toByteArray()))
    }

    @Test
    fun `should keep the bundled and published 2_0 schemas in sync with a representative project`() {
        // Arrange: a 2.0 project exercising meta.commitHash, per-node contentHash, node + edge metrics,
        // attribute types and descriptors, the dependency lens's graph flags, node levels and whole logical
        // layer, an opaque domain lens and a plugin lens. Because the strict 2.0 schema forbids unknown properties, a new
        // field on the CcJsonV2 DTO would serialize here and fail both validations until the schemas catch up.
        val appNode = Node("App.kt", NodeType.File, mapOf("rloc" to 120.0, "mcc" to 8.0), "", setOf(), checksum = "abc123")
        val otherNode = Node("Other.kt", NodeType.File, mapOf("rloc" to 30.0), "", setOf(), checksum = "def456")
        val srcNode = Node("src", NodeType.Folder, emptyMap(), "", setOf(appNode, otherNode))
        val root = Node("root", NodeType.Folder, emptyMap(), "", setOf(srcNode))
        val edges =
            listOf(
                Edge("/root/src/App.kt", "/root/src/Other.kt", mapOf("pairingRate" to 42.0), isCyclic = true, isPointingUpwards = true)
            )
        val dependencyNodes =
            mapOf(
                NodeId.fromSegments(listOf("src", "App.kt"), NodeType.File) to DependencyNode(2),
                NodeId.fromSegments(listOf("src", "Other.kt"), NodeType.File) to DependencyNode(0)
            )
        val appId = NodeId.fromSegments(listOf("src", "App.kt"), NodeType.File)
        val otherId = NodeId.fromSegments(listOf("src", "Other.kt"), NodeType.File)
        val namespaces = mapOf("com" to DependencyNamespace(0), "com.example" to DependencyNamespace(0, parent = "com"))
        val leaves =
            mapOf(
                appId to
                    mapOf(
                        "Creature" to DependencyLeaf("class", language = "kotlin", namespace = "com.example", level = 2),
                        "Creature.Claw" to DependencyLeaf("class", name = "Claw", language = "kotlin", parent = "Creature")
                    ),
                otherId to mapOf("HitPoints" to DependencyLeaf("valueclass", language = "kotlin", namespace = "com.example", level = 0))
            )
        val leafEdges =
            listOf(
                LeafEdge(
                    appId,
                    "Creature",
                    otherId,
                    "HitPoints",
                    mapOf("dependencies" to 1),
                    listOf("inheritance"),
                    isCyclic = true,
                    isPointingUpwards = true
                )
            )
        val attributeTypes =
            mapOf(
                "nodes" to mutableMapOf("rloc" to AttributeType.ABSOLUTE),
                "edges" to mutableMapOf("pairingRate" to AttributeType.RELATIVE)
            )
        val attributeDescriptors =
            mapOf(
                "rloc" to AttributeDescriptor(title = "Real Lines of Code", direction = 1, analyzers = setOf("UnifiedParser")),
                "pairingRate" to AttributeDescriptor(title = "Pairing Rate", direction = -1)
            )
        val domainLens = """{"nodes":{"app-id":{"words":[{"text":"invoice","frequency":12,"tfidf":0.42}]}}}"""
        val project =
            Project(
                "my-project",
                listOf(root),
                Project.API_VERSION,
                LensSet
                    .fromLegacy(edges, attributeTypes, attributeDescriptors)
                    .let {
                        it.copy(
                            dependency =
                                it.dependency.copy(
                                    nodes = dependencyNodes,
                                    namespaces = namespaces,
                                    leaves = leaves,
                                    leafEdges = leafEdges
                                )
                        )
                    }.copy(
                        opaqueLenses = mapOf("domain" to JsonParser.parseString(domainLens)),
                        pluginLenses = mapOf(
                            "report" to PluginLens(1, mapOf(appId to JsonParser.parseString("{}")), JsonParser.parseString("[]"))
                        )
                    ),
                commitHash = "a1b2c3d"
            )
        val json = ProjectSerializer.serializeToString(project)

        // Act + Assert: validates against the bundled check schema (ccsh check) ...
        validator.validate(ByteArrayInputStream(json.toByteArray()))
        // ... and against the published standalone 2.0 schema, so neither drifts from the DTO.
        val publishedSchema =
            SchemaLoader
                .builder()
                .draftV7Support()
                .schemaJson(JSONObject(JSONTokener(File("../../../../dev_docs/cc-json-2.0.schema.json").readText())))
                .build()
                .load()
                .build()
        publishedSchema.validate(JSONObject(JSONTokener(json)))
    }

    @Test
    fun `should reject a 2_0 file node that has children`() {
        val fileWithChildren =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"r","name":"root","type":"Folder","children":[""" +
                """{"id":"f","name":"a.kt","type":"File","children":[{"id":"c","name":"impossible.kt","type":"File"}]}]}],"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(fileWithChildren.toByteArray()))
        }
    }

    @Test
    fun `should throw exception on a 2_0 file missing its files array`() {
        val invalid2 = """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(invalid2.toByteArray()))
        }
    }

    @Test
    fun `should reject a 2_0-shaped file mislabeled with a 1_5 apiVersion`() {
        val mislabeled =
            """{"meta":{"projectName":"p","apiVersion":"1.5","checksum":"x"},""" +
                """"files":[{"id":"r","name":"root","type":"Folder"}],"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(mislabeled.toByteArray()))
        }
    }

    @Test
    fun `should reject a 2_0 file with an unknown property`() {
        val strayKey =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"r","name":"root","type":"Folder","childrenn":[]}],"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(strayKey.toByteArray()))
        }
    }

    @Test
    fun `should accept a newer additive 2_x minor version`() {
        // Downward-compatible policy: any major-2 minor validates, so an older tool still reads a
        // structurally-identical file stamped with a newer minor.
        val newerMinor =
            """{"meta":{"projectName":"p","apiVersion":"2.7","checksum":"x"},""" +
                """"files":[{"id":"r","name":"root","type":"Folder"}],"lenses":{}}"""

        validator.validate(ByteArrayInputStream(newerMinor.toByteArray()))
    }

    @Test
    fun `should reject a future 3_0 major version`() {
        // A breaking change is a new major; major-2 tooling must refuse it rather than misread it.
        val futureMajor =
            """{"meta":{"projectName":"p","apiVersion":"3.0","checksum":"x"},""" +
                """"files":[{"id":"r","name":"root","type":"Folder"}],"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(futureMajor.toByteArray()))
        }
    }

    @Test
    fun `should reject a 2_0 file with an empty files array`() {
        val emptyFiles = """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},"files":[],"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(emptyFiles.toByteArray()))
        }
    }

    @Test
    fun `should reject a 2_0 file with more than one root`() {
        val twoRoots =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"r1","name":"root","type":"Folder"},{"id":"r2","name":"root2","type":"Folder"}],"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(twoRoots.toByteArray()))
        }
    }

    @Test
    fun `should reject a 2_0 file whose node is missing its name`() {
        val missingName =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"r","type":"Folder"}],"lenses":{}}"""

        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(missingName.toByteArray()))
        }
    }

    @Test
    fun `should accept a 2_0 file whose metrics and edge references all resolve to node ids`() {
        // Every metrics-lens key and every edge endpoint points at an id present in the files tree.
        val resolvable =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"root-id","name":"root","type":"Folder","children":[""" +
                """{"id":"app-id","name":"App.kt","type":"File"},{"id":"lib-id","name":"Lib.kt","type":"File"}]}],""" +
                """"lenses":{"metrics":{"attributes":{"app-id":{"rloc":120},"lib-id":{"rloc":30}}},""" +
                """"dependency":{"edges":[{"fromId":"app-id","toId":"lib-id","attributes":{"pairingRate":42}}]}}}"""

        validator.validate(ByteArrayInputStream(resolvable.toByteArray()))
    }

    @Test
    fun `should reject a 2_0 file whose edge references an unknown endpoint id`() {
        // Schema-valid, but toId 'ghost-id' resolves to no node — the reader would silently drop this edge.
        val danglingEdge =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"root-id","name":"root","type":"Folder","children":[""" +
                """{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
                """"lenses":{"dependency":{"edges":[{"fromId":"app-id","toId":"ghost-id","attributes":{}}]}}}"""

        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) {
                validator.validate(ByteArrayInputStream(danglingEdge.toByteArray()))
            }
        Assertions.assertThat(thrown.message).contains("toId").contains("ghost-id")
    }

    @Test
    fun `should reject a 2_0 file whose metrics-lens key references an unknown node id`() {
        // Schema-valid, but the metrics bag is keyed by an id no node carries — the reader would silently drop it.
        val danglingMetric =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"root-id","name":"root","type":"Folder","children":[""" +
                """{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
                """"lenses":{"metrics":{"attributes":{"ghost-id":{"rloc":1}}}}}"""

        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) {
                validator.validate(ByteArrayInputStream(danglingMetric.toByteArray()))
            }
        Assertions.assertThat(thrown.message).contains("metrics-lens").contains("ghost-id")
    }

    @Test
    fun `should report every dangling reference it finds, not just the first`() {
        // One dangling metrics key and one dangling edge endpoint — both must surface in the failure message.
        val multipleDangling =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"root-id","name":"root","type":"Folder","children":[""" +
                """{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
                """"lenses":{"metrics":{"attributes":{"ghost-metric":{"rloc":1}}},""" +
                """"dependency":{"edges":[{"fromId":"app-id","toId":"ghost-edge","attributes":{}}]}}}"""

        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) {
                validator.validate(ByteArrayInputStream(multipleDangling.toByteArray()))
            }
        Assertions.assertThat(thrown.message).contains("ghost-metric").contains("ghost-edge")
    }

    @Test
    fun `should accept a logical layer whose every reference resolves`() {
        // Arrange
        val resolvable =
            withDependencyLens(
                """"namespaces":{"com":{"level":0},"com.example":{"parent":"com","level":0}},""" +
                    """"leaves":{"app-id":{"App":{"kind":"class","namespace":"com.example"},""" +
                    """"App.Inner":{"kind":"class","parent":"App"}}},""" +
                    """"leafEdges":[{"fromId":"app-id","fromLeaf":"App.Inner","toId":"app-id","toLeaf":"App"}]"""
            )

        // Act
        val validation = runCatching { validator.validate(ByteArrayInputStream(resolvable.toByteArray())) }

        // Assert
        Assertions.assertThat(validation.isSuccess).isTrue()
    }

    @Test
    fun `should reject leaves grouped under an unknown node id`() {
        // Arrange
        val danglingLeaves = withDependencyLens(""""leaves":{"ghost-id":{"Ghost":{"kind":"class"}}}""")

        // Act
        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) { validator.validate(ByteArrayInputStream(danglingLeaves.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("leaves for unknown file node id").contains("ghost-id")
    }

    @Test
    fun `should reject leaves grouped under the id of a folder`() {
        // Arrange
        val leavesOfFolder = withDependencyLens(""""leaves":{"root-id":{"App":{"kind":"class"}}}""")

        // Act
        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) { validator.validate(ByteArrayInputStream(leavesOfFolder.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("leaves for unknown file node id").contains("root-id")
    }

    @Test
    fun `should reject a leaf edge that ends at a folder`() {
        // Arrange
        val edgeIntoFolder = withDependencyLens(""""leafEdges":[{"fromId":"app-id","fromLeaf":"App","toId":"root-id","toLeaf":"App"}]""")

        // Act
        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) { validator.validate(ByteArrayInputStream(edgeIntoFolder.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("toId").contains("root-id")
    }

    @Test
    fun `should reject namespaces whose parents form a cycle`() {
        // Arrange
        val cyclicNamespaces =
            withDependencyLens(""""namespaces":{"first":{"parent":"second","level":0},"second":{"parent":"first","level":0}}""")

        // Act
        val thrown =
            assertFailsWith(
                ReferentialIntegrityException::class
            ) { validator.validate(ByteArrayInputStream(cyclicNamespaces.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("namespace 'first' with a cyclic parent chain")
    }

    @Test
    fun `should reject a leaf that names itself as its parent`() {
        // Arrange
        val selfParent = withDependencyLens(""""leaves":{"app-id":{"App":{"kind":"class","parent":"App"}}}""")

        // Act
        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) { validator.validate(ByteArrayInputStream(selfParent.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("leaf 'App' with a cyclic parent chain")
    }

    @Test
    fun `should reject a leaf whose namespace the namespace table does not declare`() {
        // Arrange
        val danglingNamespace = withDependencyLens(""""leaves":{"app-id":{"App":{"kind":"class","namespace":"com.ghost"}}}""")

        // Act
        val thrown =
            assertFailsWith(
                ReferentialIntegrityException::class
            ) { validator.validate(ByteArrayInputStream(danglingNamespace.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("unknown namespace").contains("com.ghost")
    }

    @Test
    fun `should reject a leaf whose parent its file does not declare`() {
        // Arrange
        val danglingParent = withDependencyLens(""""leaves":{"app-id":{"App.Inner":{"kind":"class","parent":"Ghost"}}}""")

        // Act
        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) { validator.validate(ByteArrayInputStream(danglingParent.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("leaf 'App.Inner' with unknown parent").contains("Ghost")
    }

    @Test
    fun `should reject a namespace whose parent the namespace table does not declare`() {
        // Arrange
        val danglingParent = withDependencyLens(""""namespaces":{"com.example":{"parent":"ghost","level":0}}""")

        // Act
        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) { validator.validate(ByteArrayInputStream(danglingParent.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("namespace 'com.example' with unknown parent").contains("ghost")
    }

    @Test
    fun `should reject a leaf edge whose file node the tree does not have`() {
        // Arrange
        val danglingLeafEdge =
            withDependencyLens(
                """"leaves":{"app-id":{"App":{"kind":"class"}}},""" +
                    """"leafEdges":[{"fromId":"app-id","fromLeaf":"App","toId":"ghost-id","toLeaf":"App"}]"""
            )

        // Act
        val thrown =
            assertFailsWith(
                ReferentialIntegrityException::class
            ) { validator.validate(ByteArrayInputStream(danglingLeafEdge.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("toId").contains("ghost-id")
    }

    @Test
    fun `should reject a leaf edge whose leaf its file does not declare`() {
        // Arrange: `Ghost` is declared nowhere under app-id, though the id itself resolves.
        val danglingLeafEdge =
            withDependencyLens(
                """"leaves":{"app-id":{"App":{"kind":"class"}}},""" +
                    """"leafEdges":[{"fromId":"app-id","fromLeaf":"App","toId":"app-id","toLeaf":"Ghost"}]"""
            )

        // Act
        val thrown =
            assertFailsWith(
                ReferentialIntegrityException::class
            ) { validator.validate(ByteArrayInputStream(danglingLeafEdge.toByteArray())) }

        // Assert
        Assertions.assertThat(thrown.message).contains("toLeaf").contains("Ghost")
    }

    @Test
    fun `should check only the node ids of leaf edges when the file carries no leaf table`() {
        // Arrange
        val edgesOnly = withDependencyLens(""""leafEdges":[{"fromId":"app-id","fromLeaf":"App","toId":"app-id","toLeaf":"Helper"}]""")

        // Act
        val validation = runCatching { validator.validate(ByteArrayInputStream(edgesOnly.toByteArray())) }

        // Assert
        Assertions.assertThat(validation.isSuccess).isTrue()
    }

    @Test
    fun `should reject a leaf that is not grouped under a file node id`() {
        // Arrange
        val ungrouped = withDependencyLens(""""leaves":{"com.example.App":{"nodeIds":["app-id"],"name":"App","kind":"CLASS"}}""")

        // Act
        val validation = runCatching { validator.validate(ByteArrayInputStream(ungrouped.toByteArray())) }

        // Assert
        Assertions.assertThat(validation.exceptionOrNull()).isInstanceOf(ValidationException::class.java)
    }

    private fun withDependencyLens(tables: String): String = """{"meta":{"projectName":"p","apiVersion":"2.1","checksum":"x"},""" +
        """"files":[{"id":"root-id","name":"root","type":"Folder","children":[""" +
        """{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
        """"lenses":{"dependency":{$tables}}}"""

    @Test
    fun `should reject a 2_0 file whose dependency-lens node entry references an unknown node id`() {
        // Schema-valid, but the level is keyed by an id no node carries — the reader would drop it with a warning.
        val danglingNode =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"root-id","name":"root","type":"Folder","children":[""" +
                """{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
                """"lenses":{"dependency":{"nodes":{"ghost-id":{"level":1}}}}}"""

        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) {
                validator.validate(ByteArrayInputStream(danglingNode.toByteArray()))
            }
        Assertions.assertThat(thrown.message).contains("node entry").contains("ghost-id")
    }

    @Test
    fun `should accept a 2_0 file whose domain lens maps node ids to word banks`() {
        // Arrange: the shape DomainProjectGenerator emits — node ids live under `nodes`, each carrying a
        // `words` bank whose entries always have text + frequency and optionally tfidf.
        val validDomainLens =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"app-id","name":"root","type":"Folder"}],""" +
                """"lenses":{"domain":{"nodes":{"app-id":{"words":""" +
                """[{"text":"invoice","frequency":12,"tfidf":0.42},{"text":"customer","frequency":3}]}}}}}"""

        // Act + Assert
        validator.validate(ByteArrayInputStream(validDomainLens.toByteArray()))
    }

    @Test
    fun `should reject a 2_0 file whose domain lens skips the nodes envelope`() {
        // Arrange: the pre-envelope shape, where node ids sat directly on the lens. Rejecting it keeps a
        // stale producer from silently emitting a domain lens the reader would drop.
        val unwrappedDomainLens =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"app-id","name":"root","type":"Folder"}],""" +
                """"lenses":{"domain":{"app-id":[{"text":"invoice","frequency":12}]}}}"""

        // Act + Assert
        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(unwrappedDomainLens.toByteArray()))
        }
    }

    @Test
    fun `should reject a 2_0 file whose domain word bank is not an array`() {
        // Arrange: a hand-edited file carrying a single word object instead of the required word array —
        val objectWordBank =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"app-id","name":"root","type":"Folder"}],""" +
                """"lenses":{"domain":{"nodes":{"app-id":{"words":{"text":"invoice","frequency":12}}}}}}"""

        // Act + Assert
        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(objectWordBank.toByteArray()))
        }
    }

    @Test
    fun `should reject a 2_0 file whose domain word is missing its frequency`() {
        // Arrange: every word carries a raw occurrence count; only tfidf is optional.
        val wordWithoutFrequency =
            """{"meta":{"projectName":"p","apiVersion":"2.0","checksum":"x"},""" +
                """"files":[{"id":"app-id","name":"root","type":"Folder"}],""" +
                """"lenses":{"domain":{"nodes":{"app-id":{"words":[{"text":"invoice"}]}}}}}"""

        // Act + Assert
        assertFailsWith(ValidationException::class) {
            validator.validate(ByteArrayInputStream(wordWithoutFrequency.toByteArray()))
        }
    }

    @Test
    fun `should accept a plugin lens whose envelope holds a data version, node entries and data`() {
        // Arrange
        val document = documentWithLenses(""""plugin:report":{"dataVersion":1,"nodes":{"app-id":{"isTest":true}},"data":[1,2]}""")

        // Act + Assert
        validator.validate(document.byteInputStream())
    }

    @Test
    fun `should reject a plugin lens without a data version`() {
        // Arrange
        val document = documentWithLenses(""""plugin:report":{"nodes":{}}""")

        // Act + Assert
        assertFailsWith(ValidationException::class) { validator.validate(document.byteInputStream()) }
    }

    @Test
    fun `should reject a plugin lens whose data version is below one`() {
        // Arrange
        val document = documentWithLenses(""""plugin:report":{"dataVersion":0}""")

        // Act + Assert
        assertFailsWith(ValidationException::class) { validator.validate(document.byteInputStream()) }
    }

    @Test
    fun `should reject a plugin lens with a key outside its envelope`() {
        // Arrange
        val document = documentWithLenses(""""plugin:report":{"dataVersion":1,"extra":{}}""")

        // Act + Assert
        assertFailsWith(ValidationException::class) { validator.validate(document.byteInputStream()) }
    }

    @Test
    fun `should reject a lens with the plugin prefix whose id is not a valid plugin id`() {
        // Arrange
        val document = documentWithLenses(""""plugin:Report_1":{"dataVersion":1}""")

        // Act + Assert
        assertFailsWith(ValidationException::class) { validator.validate(document.byteInputStream()) }
    }

    @Test
    fun `should accept an unknown lens without the plugin prefix as it is`() {
        // Arrange
        val document = documentWithLenses(""""experimental":{"anything":[1]}""")

        // Act + Assert
        validator.validate(document.byteInputStream())
    }

    private fun documentWithLenses(lenses: String): String = """{"meta":{"projectName":"p","apiVersion":"2.1","checksum":"x"},""" +
        """"files":[{"id":"root-id","name":"root","type":"Folder","children":[{"id":"app-id","name":"App.kt","type":"File"}]}],""" +
        """"lenses":{$lenses}}"""

    @Test
    fun `should reject a file with a cluster member whose node id it does not declare`() {
        // Arrange
        val document = documentWithClusters(ClusterMember("unknownNodeId", 0.5))

        // Act
        val thrown =
            assertFailsWith(ReferentialIntegrityException::class) {
                validator.validate(document.byteInputStream())
            }

        // Assert
        Assertions.assertThat(thrown.message).contains("unknownNodeId")
    }

    @Test
    fun `should accept a weighted clustering whose weights sum to exactly one in decimal`() {
        // Arrange
        val rootId = NodeId.fromSegments(emptyList(), NodeType.Folder)
        val document = documentWithClusters(ClusterMember(rootId, 0.1), ClusterMember(rootId, 0.2), ClusterMember(rootId, 0.7))

        // Act & Assert
        validator.validate(document.byteInputStream())
    }

    private fun documentWithClusters(vararg members: ClusterMember): String {
        val document = JsonParser.parseString(ProjectSerializer.serializeToString(Project("p"))).asJsonObject
        val clusters = members.withIndex().joinToString(",") { (index, member) ->
            """{"id":"c$index","name":"C$index","members":[{"nodeId":"${member.nodeId}","weight":${member.weight}}]}"""
        }
        document.getAsJsonObject("lenses").add(
            "clusters",
            JsonParser.parseString(
                """{"clusterings":{"o":{"title":"O","membership":"weighted","analyzers":["x"],"clusters":[$clusters]}}}"""
            )
        )
        return document.toString()
    }

    @Test
    fun `should reject an unwrapped legacy 1_x file with a convert hint`() {
        // Act
        val thrown =
            assertFailsWith(LegacyFileException::class) {
                validator.validate(this.javaClass.classLoader.getResourceAsStream("invalidFile.json")!!)
            }

        // Assert
        Assertions.assertThat(thrown.message).contains("convert")
    }

    @Test
    fun `should throw exception if no json file`() {
        assertFailsWith(JSONException::class) {
            validator.validate(this.javaClass.classLoader.getResourceAsStream("invalidJson.json")!!)
        }
    }

    @Test
    fun `should stop execution if input files are invalid`() {
        mockkObject(InputHelper)
        every {
            InputHelper.isInputValid(any(), any())
        } returns false

        System.setErr(PrintStream(errContent))
        CommandLine(ValidationTool()).execute("thisDoesNotExist.cc.json").toString()
        System.setErr(originalErr)

        Assertions
            .assertThat(errContent.toString())
            .contains("Input invalid file for ValidationTool, stopping execution")
    }
}
