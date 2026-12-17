---
title: "Validation Tool"
description: "Check with ccsh check that a cc.json file follows the 2.x schema, that every metric, edge and dependency entry points to a real node, and that plugin lenses match their plugin."
---

The Validation Tool (`ccsh check`) tells you whether a file is a valid cc.json file. Use it when you write or change
cc.json files by hand or with your own tooling, before you open them in the visualization or pass them to other
commands.

## Quick start

```bash
ccsh check project.cc.json.gz
```

If the file is valid, the command prints nothing. Otherwise it stops with an error that names what is wrong.

## Options

| Option            | Description                                                                               |
| ----------------- | ----------------------------------------------------------------------------------------- |
| `FILE`            | file to validate                                                                          |
| `--plugin PLUGIN` | plugin (`.ccplugin`) to check the content of its lens against; repeat for several plugins |
| `-h, --help`      | show the help and exit                                                                    |

```text
Usage: ccsh check [-h] [--plugin=PLUGIN]... FILE
```

## What is checked

Plain and gzip-compressed files are both accepted.

**Schema.** The file must match the cc.json 2.x schema:

- `meta.apiVersion` has major version 2, such as `2.0` or `2.1`.
- `files` holds exactly one root node.
- Every node has an `id`, a `name` and a `type`, and a node of type `File` has no children.
- Properties the schema does not know are rejected on `meta`, on file nodes and on edges.

**References.** Every reference must point to something the file declares:

- every node id in the metrics lens points to a node,
- every edge starts and ends at a node,
- every node, leaf and leaf edge in the dependency lens points to a node or file,
- every leaf names a declared namespace and parent, and every namespace a declared parent,
- no leaf and no namespace is its own ancestor: a chain of parents that loops back is reported as cyclic.

**Plugin lenses.** A lens a plugin brings, `plugin:<id>`, is checked for its envelope: a `dataVersion`, and
optionally `nodes` and `data`. Its content is checked only against a plugin you pass with `--plugin`:

```bash
ccsh check combined.cc.json --plugin report.ccplugin
```

- the lens has the `dataVersion` the plugin's manifest declares,
- every entry in `nodes` points to a node and matches the manifest's `nodeSchema`,
- `data` matches the manifest's `dataSchema`,
- the lens carries no part the manifest declares no schema for.

A plugin lens without a matching `--plugin` is not checked further: the tool prints a warning and still succeeds.

A legacy 1.x file is not validated. The tool stops with the hint to upgrade it with
[`ccsh convert`](/docs/filter/convert) first.

## Related

- [Convert Tool](/docs/filter/convert): upgrade a legacy 1.x file
- [Inspection Tool](/docs/filter/inspection-tool): print the folder structure of a map
