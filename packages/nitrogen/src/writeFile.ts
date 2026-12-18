import path from 'path'
import { promises as fs } from 'fs'
import { capitalizeName } from './utils.js'
import type { SourceFile } from './syntax/SourceFile.js'
import chalk from 'chalk'
import { Logger } from './Logger.js'
import { NitroConfig } from './config/NitroConfig.js'

/** Files a run already wrote, and which HybridObject wrote them. */
export type WrittenFiles = Map<string, { content: string; owner: string }>

/**
 * Writes the given file to disk and returns its actual path.
 * With `written`, throws instead of replacing a file another HybridObject wrote with different content.
 */
export async function writeFile(
  basePath: string,
  file: Omit<SourceFile, 'language'> & { language?: string },
  written?: { files: WrittenFiles; owner: string }
): Promise<string> {
  let directory = file.subdirectory
  if (file.language === 'c++' && file.name.endsWith('.hpp')) {
    const visibility = file.headerVisibility ?? (file.platform === 'shared' ? 'public' : 'private')
    directory = [...directory, ...NitroConfig.current.getCxxHeaderDirectory(visibility)]
  }
  const filepath = path.join(basePath, ...directory, file.name)
  const language = capitalizeName(file.language ?? 'config')
  Logger.debug(`          ${chalk.dim(language)}: Creating ${file.name}...`)

  const content = file.content.replaceAll(/[ \t]+$/gm, '').trim() + '\n'
  if (written != null) {
    const previous = written.files.get(filepath)
    if (previous != null && previous.content !== content) {
      throw new Error(
        `${previous.owner} and ${written.owner} both generate ${file.name} with different content. Rename one of the types they declare.`
      )
    }
    written.files.set(filepath, { content: content, owner: written.owner })
  }

  const dir = path.dirname(filepath)
  // Create directory if it doesn't exist yet
  await fs.mkdir(dir, { recursive: true })

  // Write file
  await fs.writeFile(filepath, content, 'utf8')

  return filepath
}
