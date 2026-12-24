import ignore from "ignore"

export type IgnoreEngine = ReturnType<typeof ignore>

/** What a stored rule matches: the paths its include patterns match, minus those its exclude patterns match. */
export interface NodeRulePatterns {
    /** Null when every line of the rule has a `!`: it then includes every path. */
    readonly includes: string[] | null
    readonly excludes: string[]
}

export type TransformedPathMatcher = (transformedPath: string) => boolean

const RULE_NEGATION = "!"
const SEPARATED_PATTERN = /(?:\\.|[^,])+/g
const RELATIVE_ROOT = "./"

export function transformPath(toTransform: string) {
    let removeNumberOfCharactersFromStart = 2

    if (toTransform.startsWith("/")) {
        removeNumberOfCharactersFromStart = 1
    } else if (!toTransform.startsWith("./")) {
        return toTransform
    }

    return toTransform.slice(removeNumberOfCharactersFromStart)
}

/**
 * A rule is a comma-separated list of patterns, one line each: a path matches when any line without
 * a `!` matches it and no line with a `!` does. A `!` in front of the whole rule marks every line.
 * A comma escaped as `\,` belongs to the pattern.
 */
export function toRuleLines(rulePath: string): string[] {
    const rule = rulePath.trimStart()
    if (!rule.startsWith(RULE_NEGATION)) {
        return splitPatterns(rule)
    }
    return splitPatterns(rule.slice(RULE_NEGATION.length)).map(pattern => RULE_NEGATION + withoutNegation(pattern))
}

export function parseNodeRule(rulePath: string): NodeRulePatterns {
    const lines = toRuleLines(rulePath)
    const added = lines.filter(line => !line.startsWith(RULE_NEGATION))
    const subtracted = lines.filter(line => line.startsWith(RULE_NEGATION)).map(withoutNegation)
    const includesEveryPath = added.length === 0 && subtracted.length > 0
    return { includes: includesEveryPath ? null : toGitignorePatterns(added), excludes: toGitignorePatterns(subtracted) }
}

const splitPatterns = (patternList: string) =>
    (patternList.match(SEPARATED_PATTERN) ?? []).map(pattern => pattern.trimStart()).filter(pattern => pattern.length > 0)

const withoutNegation = (pattern: string) => (pattern.startsWith(RULE_NEGATION) ? pattern.slice(RULE_NEGATION.length) : pattern)

const toGitignorePatterns = (patterns: string[]) => patterns.map(pattern => withRootAnchor(toGitignorePattern(pattern)))

/** gitignore anchors a pattern at the root with a leading `/`, and knows no `./`. */
const withRootAnchor = (pattern: string) => (pattern.startsWith(RELATIVE_ROOT) ? pattern.slice(RELATIVE_ROOT.length - 1) : pattern)

function toGitignorePattern(pattern: string) {
    if (isAnchoredAtRoot(pattern) || pattern.startsWith("*") || pattern.endsWith("*")) {
        return pattern
    }
    return isQuoted(pattern) ? pattern.slice(1, -1) : `*${pattern}*`
}

export const isAnchoredAtRoot = (pattern: string) => pattern.startsWith("/") || pattern.startsWith(RELATIVE_ROOT)

export const escapeGlob = (name: string) => name.replace(/[*?[\]\\,]/g, String.raw`\$&`)

/** The rule that hits exactly one node, even when its name holds characters a rule would read. */
export const ruleForNodePath = (nodePath: string) => escapeGlob(nodePath)

/** All rules a node may be stored under: rules saved by earlier versions hold its commas unescaped. */
export function storedRulesForNodePath(nodePath: string): string[] {
    const rule = ruleForNodePath(nodePath)
    return nodePath.includes(",") ? [rule, rule.replaceAll(String.raw`\,`, ",")] : [rule]
}

const isQuoted = (pattern: string) => pattern.startsWith('"') && pattern.endsWith('"')

export function createRuleMatcher({ includes, excludes }: NodeRulePatterns): TransformedPathMatcher {
    const includeEngine = includes === null ? null : ignore().add(includes)
    const excludeEngine = excludes.length === 0 ? null : ignore().add(excludes)
    return transformedPath => (includeEngine === null || includeEngine.ignores(transformedPath)) && !excludeEngine?.ignores(transformedPath)
}

/** Whether a rule only adds paths, so it can share one engine with other such rules. */
export const isPlainInclusion = ({ includes, excludes }: NodeRulePatterns) => includes !== null && excludes.length === 0

/**
 * The matching engine one list of rules builds: plain inclusions merge into one engine, while rules
 * that subtract paths need a matcher each because they affect paths their patterns do not name.
 */
export function buildRuleEngines(rules: { path: string }[]) {
    const combined = ignore()
    let hasPositiveRule = false
    const subtractingMatchers: TransformedPathMatcher[] = []

    for (const rule of rules) {
        const patterns = parseNodeRule(rule.path)
        if (isPlainInclusion(patterns)) {
            combined.add(patterns.includes)
            hasPositiveRule = true
        } else {
            subtractingMatchers.push(createRuleMatcher(patterns))
        }
    }

    // plain loops instead of Array.some: these run once per node over the whole map
    const matchesTransformed = (transformedPath: string): boolean => {
        if (hasPositiveRule && combined.ignores(transformedPath)) {
            return true
        }
        for (const matches of subtractingMatchers) {
            if (matches(transformedPath)) {
                return true
            }
        }
        return false
    }

    return { combined, hasPositiveRule, matchesTransformed }
}
