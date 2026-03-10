const fs = require('fs')
const path = require('path')

const sourceDir = path.resolve(__dirname, '../node_modules/@vant/weapp/lib')
const targetDir = path.resolve(__dirname, '../miniprogram_npm/@vant/weapp')

function ensureDir(dirPath) {
  fs.mkdirSync(dirPath, { recursive: true })
}

function removeDir(dirPath) {
  if (fs.existsSync(dirPath)) {
    fs.rmSync(dirPath, { recursive: true, force: true })
  }
}

function copyDir(source, target) {
  ensureDir(target)
  const entries = fs.readdirSync(source, { withFileTypes: true })
  entries.forEach((entry) => {
    const sourcePath = path.join(source, entry.name)
    const targetPath = path.join(target, entry.name)
    if (entry.isDirectory()) {
      copyDir(sourcePath, targetPath)
      return
    }
    fs.copyFileSync(sourcePath, targetPath)
  })
}

if (!fs.existsSync(sourceDir)) {
  throw new Error(`Vant source not found: ${sourceDir}`)
}

removeDir(targetDir)
copyDir(sourceDir, targetDir)
console.log('Vant files synced to miniprogram_npm')
