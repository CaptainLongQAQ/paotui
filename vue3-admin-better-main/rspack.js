#!/usr/bin/env node

process.noDeprecation = true

const { rspack } = require('@rspack/core')
const { RspackDevServer } = require('@rspack/dev-server')
const path = require('path')
const { donationConsole } = require('./layouts')

donationConsole()

const configPath = path.resolve(__dirname, 'rspack.config.js')
const config = require(configPath)
const command = process.argv[2]
const mode = command === 'build' ? 'production' : 'development'

process.env.NODE_ENV = mode
process.env.WEBPACK_ENV = mode
process.env.BABEL_ENV = mode
process.env.VUE_APP_MOCK_ENABLE = 'false'

config.mode = mode

async function start() {
  if (mode === 'production') {
    rspack(config).run((err, stats) => {
      if (err) {
        console.error(err.stack || err)
        if (err.details) console.error(err.details)
        process.exit(1)
        return
      }

      if (stats.hasErrors()) console.error(stats.toJson().errors)
      if (stats.hasWarnings()) console.warn(stats.toJson().warnings)

      console.log(
        stats.toString({
          colors: true,
          modules: false,
          children: false,
          chunks: false,
          chunkModules: false,
        })
      )
    })
    return
  }

  const compiler = rspack(config)
  const devServerOptions = config.devServer || {}
  const server = new RspackDevServer(devServerOptions, compiler)

  try {
    await server.start()
  } catch (error) {
    console.error('启动 RspackDevServer 失败:', error)
    process.exit(1)
  }
}

start()