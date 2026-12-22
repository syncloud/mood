local name = "mood";
local sdk = "ubuntu-standalone-20240812";
local python = "3.12-slim-bookworm";
local github_release = "1.0.0";

local build() = {
    kind: "pipeline",
    type: "docker",
    name: "android",

    platform: {
        os: "linux",
        arch: "amd64"
    },
    steps: [
        {
            name: "build",
            image: "runmymind/docker-android-sdk:" + sdk,
            environment: {
                KEY_STORE: {
                    from_secret: "KEY_STORE"
                },
                ANDROID_STORE_PASSWORD: {
                    from_secret: "ANDROID_STORE_PASSWORD"
                },
                ANDROID_KEY_ALIAS: {
                    from_secret: "ANDROID_KEY_ALIAS"
                },
                ANDROID_KEY_PASSWORD: {
                    from_secret: "ANDROID_KEY_PASSWORD"
                }
            },
            commands: [
                "ci/build.sh"
            ]
        },
        {
            name: "publish to github",
            image: "plugins/github-release:" + github_release,
            settings: {
                api_key: {
                    from_secret: "github_token"
                },
                files: [ "artifact/*.apk", "artifact/*.aab" ],
                overwrite: true,
                file_exists: "overwrite"
            },
            when: {
                event: [ "tag" ]
            }
        },
        {
            name: "check play",
            image: "python:" + python,
            environment: {
                PLAY_SERVICE_ACCOUNT: {
                    from_secret: "PLAY_SERVICE_ACCOUNT"
                }
            },
            commands: [
                "ci/check.sh"
            ],
            when: {
                event: [ "tag" ]
            }
        },
        {
            name: "publish to play",
            image: "python:" + python,
            environment: {
                PLAY_SERVICE_ACCOUNT: {
                    from_secret: "PLAY_SERVICE_ACCOUNT"
                }
            },
            commands: [
                "ci/publish.sh"
            ],
            when: {
                event: [ "tag" ]
            }
        },
        {
            name: "artifact",
            image: "appleboy/drone-scp",
            settings: {
                host: {
                    from_secret: "artifact_host"
                },
                username: "artifact",
                key: {
                    from_secret: "artifact_key"
                },
                timeout: "2m",
                command_timeout: "2m",
                target: "/home/artifact/repo/" + name + "/${DRONE_BUILD_NUMBER}",
                source: "artifact/*",
                strip_components: 1
            },
            when: {
                status: [ "failure", "success" ]
            }
        }
    ],
    trigger: {
        event: [ "push", "tag" ]
    }
};

[
    build()
]
