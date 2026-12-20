package com.colamanlabs.simpletcpproxy.proxy;

import io.netty.util.concurrent.EventExecutor;
import io.netty.util.concurrent.EventExecutorChooserFactory.EventExecutorChooser;

/**
 * 워커 스레드(이벤트 루프) 1개에 클라이언트 1명만 배정한다.
 * <p>
 * Netty 기본 chooser 는 워커를 돌아가며(round-robin) 골라 한 워커에 여러 연결이 붙는다.
 * 이 chooser 는 비어 있는 워커만 골라 사용 중으로 표시하고, 연결이 닫히면 release 로 반납받는다.
 * 빈 워커는 앞 번호부터 고른다. 이벤트 루프 스레드는 처음 배정될 때 생기므로,
 * 스레드 수는 동시 접속이 가장 많았던 만큼만 늘어난다.
 * <p>
 * next() 는 boss 스레드에서, release() 는 각 워커 스레드에서 호출되므로 모든 메서드를 synchronized 로 묶는다.
 */
public class WorkerAssigner implements EventExecutorChooser
{
    private final EventExecutor[] workers;

    /**
     * 워커별 사용 중 여부 (workers 와 같은 인덱스)
     */
    private final boolean[] busy;

    public WorkerAssigner(EventExecutor[] workers)
    {
        this.workers = workers;
        this.busy = new boolean[workers.length];
    }

    /**
     * 비어 있는 워커를 골라 사용 중으로 표시하고 돌려준다.
     * 비어 있는 워커가 없으면 예외를 던진다. (Netty 가 해당 연결을 강제로 닫는다)
     */
    @Override
    public synchronized EventExecutor next()
    {
        for (int i = 0; i < workers.length; ++i)
        {
            if (busy[i] == false)
            {
                busy[i] = true;
                return workers[i];
            }
        }
        throw new IllegalStateException("비어 있는 워커 스레드가 없습니다");
    }

    /**
     * 비어 있는 워커가 하나라도 있는지 확인한다.
     */
    public synchronized boolean hasFreeWorker()
    {
        for (int i = 0; i < busy.length; ++i)
        {
            if (busy[i] == false)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 연결이 끝난 워커를 반납한다.
     */
    public synchronized void release(EventExecutor worker)
    {
        for (int i = 0; i < workers.length; ++i)
        {
            if (workers[i] == worker)
            {
                busy[i] = false;
                return;
            }
        }
    }

    /**
     * 사용 중인 워커 개수
     */
    public synchronized int getBusyCount()
    {
        int count = 0;
        for (int i = 0; i < busy.length; ++i)
        {
            if (busy[i] == true)
            {
                ++count;
            }
        }
        return count;
    }

    /**
     * 전체 워커 개수 (= 동시 접속 상한)
     */
    public int getWorkerCount()
    {
        return workers.length;
    }
}
